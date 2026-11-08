package br.com.adocao.system.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class EmailRecuperacao {

    private final ObjectProvider<JavaMailSender> enviador;
    private final String host;
    private final String remetente;
    private final boolean mostrarLinkNoLog;

    public EmailRecuperacao(
            ObjectProvider<JavaMailSender> enviador,
            @Value("${spring.mail.host:}") String host,
            @Value("${recuperacao.remetente}") String remetente,
            @Value("${recuperacao.mostrar-link-no-log:false}") boolean mostrarLinkNoLog) {
        this.enviador = enviador;
        this.host = host;
        this.remetente = remetente;
        this.mostrarLinkNoLog = mostrarLinkNoLog;
    }

    // Assíncrono: o tempo de resposta não pode revelar se o e-mail informado tem cadastro.
    @Async
    public void enviar(String email, String nome, String link) {
        JavaMailSender servidor = enviador.getIfAvailable();

        if (host.isBlank() || servidor == null) {
            if (mostrarLinkNoLog) {
                log.info("Sem servidor de e-mail. Link de recuperação de {}: {}", email, link);
            } else {
                log.warn("Recuperação de senha solicitada, mas SPRING_MAIL_HOST não está configurado");
            }
            return;
        }

        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(remetente);
        mensagem.setTo(email);
        mensagem.setSubject("AdotaLar: redefinição de senha");
        mensagem.setText("""
                Olá, %s.

                Recebemos um pedido para redefinir sua senha no AdotaLar.
                Para criar uma nova senha, abra o link abaixo em até 30 minutos:

                %s

                Se não foi você, ignore este e-mail. Sua senha continua a mesma.
                """.formatted(nome, link));

        try {
            servidor.send(mensagem);
        } catch (RuntimeException e) {
            log.error("Falha ao enviar o e-mail de recuperação de senha", e);
        }
    }
}
