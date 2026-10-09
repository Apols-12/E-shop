package com.example.services

import io.ktor.server.config.ApplicationConfig
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

object EmailService {
    private lateinit var session: Session
    private lateinit var from: String

    fun init(config: ApplicationConfig) {
        val props = Properties().apply {
            put("mail.smtp.host", config.property("email.host").getString())
            put("mail.smtp.port", config.property("email.port").getString())
            /*put("mail.smtp.auth", config.property("email.auth").getString())
            put("mail.smtp.starttls.enable", config.property("email.starttls").getString())*/
        }

        val authenticator = if (config.property("email.auth").getString().toBoolean()) {
            object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(
                        config.property("email.username").getString(),
                        config.property("email.password").getString()
                    )
                }
            }
        } else null

        session = Session.getInstance(props, authenticator)
        from = config.property("email.from").getString()
    }

    fun sendVerificationEmail(to: String, code: String) {
        val subject = "Verify Your Email Address"
        val content = """
            <h2>Welcome to Shop Platform!</h2>
            <p>Your verification code is: <strong>$code</strong></p>
            <p>This code will expire in 24 hours.</p>
        """.trimIndent()
        sendEmail(to, subject, content)
    }

    fun sendPasswordResetEmail(to: String, code: String) {
        val subject = "Password Reset Request"
        val content = """
            <h2>Password Reset</h2>
            <p>Your password reset code is: <strong>$code</strong></p>
            <p>This code will expire in 1 hour.</p>
        """.trimIndent()
        sendEmail(to, subject, content)
    }

    private fun sendEmail(to: String, subject: String, content: String) {
        try {
            val message = MimeMessage(session).apply {
                setFrom(InternetAddress("noreply@shopplatform.td", to))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(to))
                setSubject(subject)
                setContent(content, "text/html; charset=utf-8")
            }
            Transport.send(message)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
