package com.lab.share.auth.usage;

import com.lab.share.auth.security.CurrentUser;
import com.lab.share.auth.usage.UsageQueryDtos.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lab/usage")
@PreAuthorize("hasAnyRole('USER','ADMIN')")
public class UsageQueryController {
  private final UsageQueryService service;
  public UsageQueryController(UsageQueryService service) {this.service=service;}
  @GetMapping
  public ListResponse list(@AuthenticationPrincipal CurrentUser user,@RequestParam MultiValueMap<String,String> params) {return service.list(user,params);}
  @GetMapping("/search")
  public PageResponse search(@AuthenticationPrincipal CurrentUser user,@RequestParam MultiValueMap<String,String> params) {return service.search(user,params);}
}
