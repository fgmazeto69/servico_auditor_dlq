package br.com.fgmazeto.dlqauditor.adapter.in.sqs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.fgmazeto.dlqauditor.application.usecase.RegisterDeadLetterMessageCommand;
import br.com.fgmazeto.dlqauditor.application.usecase.RegisterDeadLetterMessageUseCase;
import br.com.fgmazeto.dlqauditor.domain.model.DeadLetterAudit;
import io.awspring.cloud.sqs.annotation.SqsListener;

@Component
public class DlqMessageListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(DlqMessageListener.class);

    private final ObjectMapper objectMapper;
    private final RegisterDeadLetterMessageUseCase registerDeadLetterMessageUseCase;

    public DlqMessageListener(
            ObjectMapper objectMapper,
            RegisterDeadLetterMessageUseCase registerDeadLetterMessageUseCase
    ) {
        this.objectMapper = objectMapper;
        this.registerDeadLetterMessageUseCase = registerDeadLetterMessageUseCase;
    }

    @SqsListener(value = "${audit.aws.sqs.dlq-name}")
    public void listen(String payload) {

        LOGGER.info("Mensagem recebida da DLQ: {}", payload);

        DeadLetterAudit audit = registerDeadLetterMessageUseCase.execute(
                new RegisterDeadLetterMessageCommand(
                        "sourceQueueName",
                        payload,
                        null,
                        "Erro original nao informado."
                )
        );

        LOGGER.info(
                "Mensagem da DLQ persistida com sucesso. errorId={} severity={}",
                audit.errorId(),
                audit.severity()
        );
    }
}