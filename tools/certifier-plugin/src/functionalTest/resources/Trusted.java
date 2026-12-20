import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.util.Arrays;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

class Trusted {
    public static void main(String[] args) throws Exception {
        var certificate = CertificateFactory.getInstance("X.509").generateCertificate(System.in);
        var factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init((KeyStore) null);
        for (var manager : factory.getTrustManagers()) {
            if (manager instanceof X509TrustManager trust && Arrays.asList(trust.getAcceptedIssuers()).contains(certificate)) {
                System.out.print(true);
                return;
            }
        }
        System.out.print(false);
    }
}
