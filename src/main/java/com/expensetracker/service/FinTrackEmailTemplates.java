package com.expensetracker.service;

import java.net.URI;

public final class FinTrackEmailTemplates {

    private FinTrackEmailTemplates() {
    }

    public static String verification(String link) {

        return render(
                "Welcome to FinTrack",
                "Verify your email address",
                "Please verify your email address to activate your FinTrack account and start managing your finances.",
                "Verify Email Address",
                "This link expires in 24 hours.",
                "If you did not register, ignore this email.",
                link);
    }

    public static String passwordReset(String link) {

        return render(
                "FinTrack Password Recovery",
                "Reset your password",
                "A password reset was requested for your FinTrack account. Use the secure link below to choose a new password.",
                "Reset Password",
                "This link expires in 15 minutes.",
                "If you did not request this, ignore this email.",
                link);
    }

    private static String render(
            String title,
            String heading,
            String message,
            String button,
            String expiry,
            String securityNotice,
            String link) {

        String safeLink = escapeHtml(
                validateLink(link));

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1">
                    <title>%s</title>
                </head>

                <body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#0f172a;">

                <table role="presentation"
                       width="100%%"
                       cellspacing="0"
                       cellpadding="0"
                       border="0"
                       style="background:#f1f5f9;">

                    <tr>
                        <td align="center"
                            style="padding:32px 12px;">

                            <table role="presentation"
                                   width="100%%"
                                   cellspacing="0"
                                   cellpadding="0"
                                   border="0"
                                   style="max-width:600px;background:#ffffff;border:1px solid #e2e8f0;border-radius:12px;">

                                <tr>
                                    <td align="center"
                                        style="background:#0f172a;padding:32px 20px;border-radius:12px 12px 0 0;">

                                        <div style="font-size:32px;font-weight:bold;color:#34d399;">
                                            FinTrack
                                        </div>

                                        <div style="font-size:13px;color:#cbd5e1;margin-top:10px;">
                                            Financial Clarity. Smarter Decisions.
                                        </div>

                                    </td>
                                </tr>

                                <tr>
                                    <td style="padding:36px 28px;">

                                        <div style="font-size:11px;letter-spacing:2px;color:#047857;font-weight:bold;">
                                            ACCOUNT SECURITY
                                        </div>

                                        <h1 style="font-size:26px;line-height:1.3;margin:16px 0;color:#0f172a;">
                                            %s
                                        </h1>

                                        <p style="font-size:16px;line-height:1.7;color:#475569;">
                                            %s
                                        </p>

                                        <table role="presentation"
                                               cellspacing="0"
                                               cellpadding="0"
                                               border="0"
                                               style="margin:28px 0;">

                                            <tr>
                                                <td bgcolor="#047857"
                                                    style="border-radius:8px;">

                                                    <a href="%s"
                                                       style="display:inline-block;padding:16px 28px;color:#ffffff;text-decoration:none;font-size:16px;font-weight:bold;">
                                                        %s
                                                    </a>

                                                </td>
                                            </tr>

                                        </table>

                                        <table role="presentation"
                                               width="100%%"
                                               cellspacing="0"
                                               cellpadding="0"
                                               border="0">

                                            <tr>
                                                <td style="background:#ecfdf5;border:1px solid #a7f3d0;border-radius:8px;padding:16px;color:#065f46;font-size:14px;line-height:1.6;">
                                                    %s
                                                    Keep this link private.
                                                </td>
                                            </tr>

                                        </table>

                                        <p style="font-size:13px;color:#64748b;line-height:1.6;margin-top:24px;">
                                            If the button does not work, copy and paste this link into your browser:
                                        </p>

                                        <p style="font-size:12px;color:#047857;word-break:break-all;overflow-wrap:anywhere;">
                                            %s
                                        </p>

                                        <hr style="border:0;border-top:1px solid #e2e8f0;margin:28px 0;">

                                        <h2 style="font-size:15px;color:#334155;">
                                            Security notice
                                        </h2>

                                        <p style="font-size:13px;color:#64748b;line-height:1.7;">
                                            %s
                                            FinTrack will never ask you to share your password or recovery link.
                                        </p>

                                        <p style="font-size:14px;color:#334155;margin-top:24px;">
                                            Regards,<br>
                                            <strong>The FinTrack Team</strong>
                                        </p>

                                    </td>
                                </tr>

                                <tr>
                                    <td align="center"
                                        style="background:#f8fafc;padding:24px;border-radius:0 0 12px 12px;border-top:1px solid #e2e8f0;">

                                        <div style="font-size:14px;font-weight:bold;color:#0f172a;">
                                            FinTrack
                                        </div>

                                        <div style="font-size:12px;color:#64748b;margin-top:8px;">
                                            Intelligent Personal Finance Platform
                                        </div>

                                        <div style="font-size:11px;color:#64748b;margin-top:12px;">
                                            Automated account security notification.
                                        </div>

                                    </td>
                                </tr>

                            </table>

                        </td>
                    </tr>

                </table>

                </body>
                </html>
                """.formatted(
                    escapeHtml(title),
                    escapeHtml(heading),
                    escapeHtml(message),
                    safeLink,
                    escapeHtml(button),
                    escapeHtml(expiry),
                    safeLink,
                    escapeHtml(securityNotice));
    }

    private static String validateLink(String link) {

        if (link == null) {

            throw new IllegalArgumentException(
                    "Invalid account link.");
        }

        URI uri = URI.create(link);

        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getFragment() != null) {

            throw new IllegalArgumentException(
                    "A valid HTTPS account link is required.");
        }

        return link;
    }

    private static String escapeHtml(String value) {

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}