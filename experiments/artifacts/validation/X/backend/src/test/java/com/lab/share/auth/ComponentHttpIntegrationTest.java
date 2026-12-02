package com.lab.share.auth;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT) @ActiveProfiles("test")
class ComponentHttpIntegrationTest {
@Autowired UserRepository users; @Autowired TokenService tokens; @LocalServerPort int port;
@Test void componentAndAdapterMustRoundtripToH2() throws Exception {
User u=new User();u.setUserName("component_fixture_x");u.setNickName("Fixture");u.setRole("user");u.setPassword("synthetic-unused-hash");u=users.saveAndFlush(u);
long id=u.getUserId();

ProcessBuilder builder=new ProcessBuilder("D:/Application/nodejs/node.exe","D:/语音识别/代码/EBMC/EBMC-main/.tmp-lab-a-docs-20261124/experiment/live-component-roundtrip.cjs","X","D:/语音识别/代码/EBMC/EBMC-main/.tmp-lab-a-docs-20261124/experiment/X","http://localhost:"+port);
builder.environment().put("NODE_API_TOKEN",tokens.issue(u));builder.environment().put("NODE_TARGET_USER_ID",Long.toString(id));builder.redirectErrorStream(true);
Process p=builder.start();boolean ended=p.waitFor(45,TimeUnit.SECONDS);if(!ended)p.destroyForcibly();
String out=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);System.out.println("COMPONENT_HTTP_X: "+out);
assertThat(ended).isTrue();assertThat(p.exitValue()).isZero();assertThat(out).contains("\"result\":\"PASS\"");
}
}
