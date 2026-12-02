package com.lab.share.auth;
import com.lab.share.auth.entity.User;
import com.lab.share.auth.repository.UserRepository;
import com.lab.share.auth.security.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class TypeProbeIntegrationTest {
@Autowired MockMvc mvc; @Autowired UserRepository users; @Autowired TokenService tokens;
@Test void jsonScalarTypeMustMatchContract() throws Exception {
User u=new User(); u.setUserName("type_probe_x");u.setNickName("Probe");u.setRole("user");u.setPassword("synthetic-unused-hash");u=users.saveAndFlush(u);
String token=tokens.issue(u);

var result=mvc.perform(put("/system/user/profile").contentType(MediaType.APPLICATION_JSON).header("Authorization","Bearer "+token).content("{\"nickName\":true,\"sex\":1,\"phonenumber\":13800138000}")).andReturn();
System.out.println("TYPE_PROBE_X: HTTP="+result.getResponse().getStatus()+" body="+result.getResponse().getContentAsString());
org.assertj.core.api.Assertions.assertThat(result.getResponse().getStatus()).isEqualTo(400);
}
}
