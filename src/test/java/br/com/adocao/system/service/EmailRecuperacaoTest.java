package br.com.adocao.system.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailRecuperacaoTest {

    private final JavaMailSender servidor = mock(JavaMailSender.class);

    @SuppressWarnings("unchecked")
    private EmailRecuperacao email(String host) {
        ObjectProvider<JavaMailSender> provedor = mock(ObjectProvider.class);
        when(provedor.getIfAvailable()).thenReturn(servidor);
        return new EmailRecuperacao(provedor, host, "site@exemplo.com", false);
    }

    @Test
    void enviaOLinkParaODestinatario() {
        email("smtp.exemplo.com").enviar("ana@x.com", "Ana", "http://site/redefinir-senha#token=abc");

        ArgumentCaptor<SimpleMailMessage> mensagem = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(servidor).send(mensagem.capture());

        assertThat(mensagem.getValue().getTo()).containsExactly("ana@x.com");
        assertThat(mensagem.getValue().getFrom()).isEqualTo("site@exemplo.com");
        assertThat(mensagem.getValue().getText()).contains("Ana", "http://site/redefinir-senha#token=abc");
    }

    @Test
    void semServidorConfiguradoNaoTentaEnviar() {
        email("").enviar("ana@x.com", "Ana", "link");

        verify(servidor, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void falhaNoEnvioNaoPropaga() {
        doThrow(new MailSendException("fora do ar")).when(servidor).send(any(SimpleMailMessage.class));

        assertThatCode(() -> email("smtp.exemplo.com").enviar("ana@x.com", "Ana", "link")).doesNotThrowAnyException();
    }
}
