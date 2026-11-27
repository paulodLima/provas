package com.provafacil.prova_facil.service

import com.provafacil.prova_facil.model.properties.EmailProperties
import jakarta.mail.MessagingException
import org.slf4j.LoggerFactory
import org.springframework.core.io.ClassPathResource
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Service

@Service
class EmailService(
    private val emailProperties: EmailProperties,
    private val mailSender: JavaMailSender,
    private val redefinicao: RedefinicaoSenhaService
) {
    private val log = LoggerFactory.getLogger(EmailService::class.java)

    fun enviarMensagemParaCriarSenha(id: Int?, email: String, nome: String, recuperarSenha: Boolean) {
        if (id == null) return
        val token = redefinicao.emitir(id) ?: return
        val link = "${emailProperties.frontendUrl.trimEnd('/')}/auth/reset/$token"
        if (emailProperties.logOnly) {
            log.info("[E-MAIL LOCAL] {}: {}", email, link)
            return
        }

        val bodyTemplate = if (recuperarSenha) emailProperties.body.accountReset else emailProperties.body.accountCreated
        val body = bodyTemplate
            .replace("{user}", nome)
            .replace("{resetPasswordLink}", link)
        sendEmail(email, emailProperties.subject.accountCreated, body)
    }

    fun sendEmail(to: String, subject: String, body: String) {
        try {
            val message = mailSender.createMimeMessage()
            val helper = MimeMessageHelper(message, true, "utf-8")

            helper.setFrom(emailProperties.from, "Equipe Prova Facil")
            helper.setTo(to)
            helper.setSubject(subject)

            val htmlContent = """
                <html>
                    <body>
                        <p>$body</p>
                        <br>
                        <img src="cid:image001" />
                    </body>
                </html>
            """.trimIndent()

            helper.setText(htmlContent, true)

            val image = ClassPathResource("imagens/prova-facil.png")
            helper.addInline("image001", image)

            mailSender.send(message)
            log.info("✅ Email enviado com sucesso para $to")
        } catch (e: MessagingException) {
            log.error("❌ Falha ao enviar e-mail: ${e.message}", e)
        }
    }
}
