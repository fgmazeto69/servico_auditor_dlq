# servico-auditor-dlq

Servico independente em Spring Boot responsavel por consumir mensagens paradas em uma Dead Letter Queue (DLQ) da AWS SQS e registrar os dados em um banco de auditoria.

## Objetivo

Quando uma mensagem chega em uma DLQ, ela representa uma falha que precisa ser analisada. Este servico funciona como um "hospital" dessas mensagens: ele escuta a DLQ, identifica a severidade do erro a partir da quantidade total de produtos do evento e salva um registro de auditoria para analise posterior.

O REgistro salvo segue o contrato principal da atividade:


```json
{
  "errorId": "uuid-gerado-pelo-servico",
  "queueName": "T02N_seu_nome_original",
  "payload": "{ ... conteudo bruto da mensagem ... }",
  "timestamp": "2026-05-07T14:30:00Z",
  "status": "PENDING_ANALYSIS",
  "severity": "HIGH"
}
```

Tambem sao persistidos `originalMessageId` e `originalError` para facilitar a rastreabilidade da mensagem dentro da SQS e guardar a causa da falha quando ela vier como atributo da mensagem.

## Arquitetura escolhida

A arquitetura escolhida foi **Hexagonal Architecture**, tambem conhecida como **Ports and Adapters**.

Escolhi essa arquitetura porque este servico tem uma regra de negocio pequena, mas muito importante: ele nao deve apenas transportar mensagens da DLQ para o banco. Ele precisa classificar a severidade da falha antes de salvar o registro. Ao mesmo tempo, ele depende de tecnologias externas que podem mudar com facilidade, como AWS SQS e banco de dados. A arquitetura hexagonal ajuda a separar essas duas preocupacoes.

Neste projeto, o centro da aplicacao nao conhece detalhes de SQS, anotacoes da AWS, JPA ou H2. O dominio sabe apenas classificar uma mensagem e representar uma auditoria. A aplicacao orquestra o caso de uso. Os adaptadores fazem a conversa com o mundo externo.

Essa separacao faz sentido para um servico de apoio como este porque:

- A fila pode mudar de AWS SQS para RabbitMQ, Kafka ou outro broker sem alterar a regra de severidade.
- O banco pode mudar de H2 para Postgres sem alterar o listener da fila nem o dominio.
- A regra de severidade fica facil de testar de forma isolada.
- O fluxo de seguranca da mensagem fica claro: primeiro persiste no banco, depois confirma a mensagem na DLQ.
- O codigo fica organizado por responsabilidade, nao apenas por tipo tecnico de classe.

## Organizacao das pastas

```text
src/main/java/br/com/fgmazeto/dlqauditor
├── adapter
│   ├── in
│   │   └── sqs
│   │       └── DlqMessageListener.java
│   └── out
│       └── persistence
│           ├── DeadLetterAuditEntity.java
│           ├── DeadLetterAuditMapper.java
│           ├── DeadLetterAuditPersistenceAdapter.java
│           └── JpaDeadLetterAuditRepository.java
├── application
│   └── usecase
│       ├── InvalidDeadLetterPayloadException.java
│       ├── RegisterDeadLetterMessageCommand.java
│       └── RegisterDeadLetterMessageUseCase.java
├── config
│   └── ClockConfig.java
└── domain
    ├── model
    │   ├── AuditStatus.java
    │   ├── DeadLetterAudit.java
    │   ├── FailedOrderEvent.java
    │   ├── OrderItem.java
    │   └── Severity.java
    ├── port
    │   └── DeadLetterAuditRepository.java
    └── service
        └── SeverityClassifier.java
```

### `domain`

Contem o nucleo da regra de negocio.

Aqui ficam os modelos `FailedOrderEvent`, `OrderItem`, `DeadLetterAudit`, `Severity` e `AuditStatus`. Tambem fica o `SeverityClassifier`, que implementa a triagem exigida:

- total de produtos maior que `100`: `HIGH`
- total entre `50` e `100`, inclusive: `MEDIUM`
- total menor que `50`: `LOW`

Esse pacote nao depende de SQS nem de JPA. Isso permite testar a regra diretamente e evita que detalhes de infraestrutura contaminem o dominio.

### `application`

Contem o caso de uso `RegisterDeadLetterMessageUseCase`.

Ele recebe o payload bruto, interpreta o evento, chama o classificador de severidade, cria o registro de auditoria com `PENDING_ANALYSIS` e salva usando uma porta (`DeadLetterAuditRepository`). A aplicacao conhece o fluxo, mas nao conhece a implementacao concreta do banco.

### `domain.port`

Define a porta `DeadLetterAuditRepository`.

Essa interface representa o contrato que o dominio/aplicacao precisam para salvar uma auditoria. A implementacao real fica fora do nucleo, no adaptador de persistencia.

### `adapter.in.sqs`

Contem o adaptador de entrada `DlqMessageListener`.

Ele usa `@SqsListener` para escutar a DLQ configurada em `audit.aws.sqs.dlq-name`. O listener trabalha com acknowledment manual. Isso e importante porque a mensagem so e confirmada/removida da DLQ depois que o caso de uso termina e o registro foi salvo com sucesso.

Fluxo:

1. Recebe a mensagem da DLQ.
2. Extrai o payload bruto e os metadados da mensagem.
3. Chama o caso de uso de auditoria.
4. Apenas depois do salvamento, chama `acknowledgement.acknowledge()`.

Se ocorrer erro no parse ou no banco, o ack nao acontece. Assim, a mensagem permanece na DLQ para nova tentativa ou investigacao.

### `adapter.out.persistence`

Contem o adaptador de saida para banco de dados.

`DeadLetterAuditPersistenceAdapter` implementa a porta `DeadLetterAuditRepository` usando Spring Data JPA. A entidade `DeadLetterAuditEntity` mapeia a tabela `dead_letter_audits`.

Usei H2 por ser simples para demonstracao e evidencias da atividade. Como a persistencia esta atras de uma porta, trocar para Postgres exigiria basicamente mudar a dependencia/configuracao e manter o contrato de repositorio.

## Configuracao

As principais variaveis podem ser configuradas por ambiente:

| Variavel | Descricao | Padrao |
| --- | --- | --- |
| `DLQ_QUEUE_NAME` | Nome da fila DLQ escutada pelo servico | `T02N_seu_nome_original_DLQ` |
| `SOURCE_QUEUE_NAME` | Nome da fila original salvo no campo `queueName` | `T02N_seu_nome_original` |
| `AWS_REGION` | Regiao da AWS | `us-east-1` |
| `AUDIT_DB_URL` | URL JDBC do banco de auditoria | `jdbc:h2:mem:dlq-audit;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE` |
| `AUDIT_DB_USER` | Usuario do banco | `sa` |
| `AUDIT_DB_PASSWORD` | Senha do banco | vazio |

## Como executar

Configure suas credenciais AWS no ambiente ou pelo AWS CLI e informe os nomes das filas:

```bash
export AWS_REGION=us-east-1
export SERVER_PORT=8082
export DLQ_QUEUE_NAME=T02N_seu_nome_original_DLQ
export SOURCE_QUEUE_NAME=T02N_seu_nome_original
./mvnw spring-boot:run
```

Se estiver usando VS Code, abra a aba **Run and Debug**, selecione **Debug Servico Auditor DLQ** e execute essa configuracao. Nao use o botao de debug enquanto um arquivo `.json` ou `.jsonc` estiver selecionado no editor, porque o VS Code pode tentar depurar o proprio arquivo de configuracao e mostrar a mensagem `You don't have an extension for debugging 'JSON with Comments'`.

Para validar sem o VS Code:

```bash
cd servico_auditor_dlq
./mvnw test
```

O H2 Console fica disponivel em:

```text
http://localhost:8082/h2-console
```

Dados para acesso padrao:

```text
JDBC URL: jdbc:h2:mem:dlq-audit
User: sa
Password:
```

Tabela principal:

```sql
select * from dead_letter_audits;
```

## Exemplo de mensagem esperada na DLQ

```json
{
  "zipCode": "80010000",
  "customerId": 1,
  "orderItems": [
    {
      "sku": 1,
      "amount": 5
    },
    {
      "sku": 2,
      "amount": 3
    }
  ],
  "origin": "SQS_QUEUE",
  "occurredAt": "2024-05-20T14:30:00Z"
}
```

Para essa mensagem, a quantidade total e `8`, entao a severidade salva sera `LOW`.

## Contrato da tabela

A tabela criada pelo JPA se chama `dead_letter_audits` e possui os principais campos:

| Coluna | Significado |
| --- | --- |
| `error_id` | UUID gerado pelo servico |
| `queue_name` | Nome da fila original relacionada ao erro |
| `payload` | Conteudo bruto da mensagem da DLQ |
| `registered_at` | Data/hora UTC em que a auditoria foi registrada |
| `status` | Status inicial, sempre `PENDING_ANALYSIS` |
| `severity` | Resultado da triagem: `LOW`, `MEDIUM` ou `HIGH` |
| `original_message_id` | ID da mensagem recebido da SQS |
| `original_error` | Erro capturado dos atributos da mensagem, quando informado |

## Evidencias esperadas

Durante a execucao, o terminal deve exibir logs semelhantes a:

```text
Mensagem recebida da DLQ. messageId=...
Mensagem persistida no banco de auditoria e removida da DLQ. errorId=... severity=LOW
```

No H2 Console, a consulta abaixo deve mostrar a mensagem persistida:

```sql
select error_id, queue_name, status, severity, registered_at, payload
from dead_letter_audits;
```

## Testes

```bash
./mvnw test
```

Os testes cobrem:

- classificacao `LOW`, `MEDIUM` e `HIGH`
- criacao do registro de auditoria com UUID, fila, payload bruto, timestamp, status e severidade

## Ajustes finais
Projeto finalizado para auditoria de mensagens DLQ.
