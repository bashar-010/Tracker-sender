import javax.mail.*;
import javax.mail.internet.*;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.Properties;
import java.util.stream.Stream;

public class Main {

    private static final String START_DIR = "C:\\Users\\basha\\Desktop\\SAM";
    private static final String FILE_EXTENSION = ".txt"; //
    private static final String SENDER_EMAIL = "bmass1377@gmail.com";
    private static final String APP_PASSWORD = "lcvt rzpm mznm elff";
    private static final String RECEIVER_EMAIL = "bmass1377@gmail.com";

    private static final Charset[] TRY_CHARSETS = new Charset[] {
            Charset.forName("UTF-8"),
            Charset.forName("Cp1256")
    };

    public static void main(String[] args) {
        Path start = Paths.get(START_DIR);
        if (!Files.exists(start) || !Files.isDirectory(start)) {
            System.err.println(" The path is incorrect or it is not a folder : " + start.toAbsolutePath());
            return;
        }

        try (Stream<Path> walk = Files.walk(start)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> FILE_EXTENSION.isEmpty() || p.toString().toLowerCase().endsWith(FILE_EXTENSION.toLowerCase()))
                    .forEach(file -> {
                        try {
                            String content = readFileWithFallbackEncodings(file);
                            if (content == null) return;            // لم نتمكن من قراءة الملف
                            if (content.trim().isEmpty()) return;   // لا ترسل ملفات فارغة

                            // أرسل نص الملف كما هو تماماً في جسم الإيميل (بدون أي إضافات)
                            sendEmailWithBodyOnly(SENDER_EMAIL, APP_PASSWORD, RECEIVER_EMAIL, content);

                            System.out.println(" The file content has been sent : " + file.getFileName());

                        } catch (Exception e) {
                            // تجاهل ملف واحد إذا أخطأ وواصل الباقي
                            System.err.println(" Error reading/sending file : " + file + " -> " + e.getMessage());
                        }
                    });

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // يقرأ الملف بتجريب ترميزات متعددة، يعيد null لو لم ينجح
    private static String readFileWithFallbackEncodings(Path file) {
        for (Charset cs : TRY_CHARSETS) {
            try {
                byte[] bytes = Files.readAllBytes(file);
                return new String(bytes, cs);
            } catch (IOException ignored) {
                // حاول الترميز التالي
            }
        }
        return null;
    }

    // يرسل إيميل حيث الـ body = النص الوحيد (تماماً كما هو)
    private static void sendEmailWithBodyOnly(String senderEmail, String appPassword, String receiverEmail, String bodyText) {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(senderEmail, appPassword);
            }
        });

        try {
            Message msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(senderEmail));
            msg.setRecipient(Message.RecipientType.TO, new InternetAddress(receiverEmail));
            // ملاحظة: حطيت subject بسيط عشان لا يصل بريده فاضي الرأس (تقدر تغيّره أو تضعه ثابت)
            msg.setSubject("File content"); // هذا ليس جزءاً من الـ body — الجسم سيحتوي فقط على محتوى الملف
            msg.setText(bodyText);
            Transport.send(msg);
        } catch (MessagingException e) {
            System.err.println(" Transmission failed : " + e.getMessage());
        }
    }
}