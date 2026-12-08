package com.lab.share.auth.usage;

import com.lab.share.auth.exception.ApiException;
import com.lab.share.auth.security.CurrentUser;
import com.lab.share.auth.usage.UsageQueryDtos.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import org.springframework.util.MultiValueMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsageQueryService {
  private final UsageQueryRepository repository;
  public UsageQueryService(UsageQueryRepository repository) {this.repository=repository;}
  private ApiException invalid() {return new ApiException(400,"查询参数不合法");}
  private Long number(String value) {
    if(value==null)return null;
    try { if(!value.matches("[0-9]+"))throw invalid(); long n=Long.parseLong(value); if(n<1)throw invalid(); return n; }
    catch(NumberFormatException e){throw invalid();}
  }
  private int page(String value,int fallback,int maximum) {
    Long n=number(value);if(n==null)return fallback;if(n>maximum)throw invalid();return n.intValue();
  }
  private LocalDate date(String value) {
    try {if(!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw invalid();return LocalDate.parse(value);}
    catch(DateTimeException e){throw invalid();}
  }
  private Filter filter(CurrentUser user,MultiValueMap<String,String> params) {
    // Check presence before parsing so even a malformed userId is forbidden to users.
    if(!user.isAdmin() && params.containsKey("userId"))throw new ApiException(403,"仅管理员可按用户筛选");
    for(String key: new String[]{"userId","equipmentId","status","dateFrom","dateTo","pageNum","pageSize"})
      if(params.containsKey(key) && params.get(key).size()!=1)throw invalid();
    Long owner=user.isAdmin()?number(params.getFirst("userId")):user.userId();
    Long equipment=number(params.getFirst("equipmentId"));String status=params.getFirst("status");
    if(status!=null && !status.equals("IN_USE") && !status.equals("COMPLETED"))throw invalid();
    String from=params.getFirst("dateFrom"),to=params.getFirst("dateTo");
    if((from==null)!=(to==null))throw invalid();
    Instant begin=null,end=null;
    if(from!=null) {
      LocalDate first=date(from),last=date(to);long days=ChronoUnit.DAYS.between(first,last);
      if(days<0 || days>30)throw invalid();
      ZoneId zone=ZoneId.of("Asia/Shanghai");begin=first.atStartOfDay(zone).toInstant();end=last.plusDays(1).atStartOfDay(zone).toInstant();
    }
    return new Filter(equipment,owner,status,begin,end,page(params.getFirst("pageNum"),1,Integer.MAX_VALUE),page(params.getFirst("pageSize"),20,100));
  }
  @Transactional(readOnly=true)
  public ListResponse list(CurrentUser user,MultiValueMap<String,String> params) {
    return new ListResponse(200,"操作成功",repository.rows(filter(user,params),false));
  }
  @Transactional(readOnly=true)
  public PageResponse search(CurrentUser user,MultiValueMap<String,String> params) {
    Filter f=filter(user,params);return new PageResponse(200,"操作成功",repository.rows(f,true),repository.count(f));
  }
}
