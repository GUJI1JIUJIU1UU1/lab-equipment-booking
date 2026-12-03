# 历史运行输出节选

为减少重复提交，本页集中保留US-10环境排错、阶段回归及一次Y验收准备构建的输出。最终回归、首次功能测试失败、真实MySQL专项和实验A关键证据仍分别保留。筛选按证据用途及重复程度，不按执行日期或成败。

下文是已有输出的节选，不是重新执行结果，也不是完整日志。每项列出原提交路径、原文件SHA-256、行数及带原行号的输出；不修改原时间、测试数量、失败或跳过信息。小文件完整展示，较长输出保留测试汇总、构建结果和时间；完整原件已逐字节备份到本地Git忽略目录。

其他历史JSON中的日志路径和哈希仍表示当时原件，可按本页路径映射查阅。当前结果见[US-10索引](us10/README.md)和[实验A索引](experiment-a/README.md)。

| 原提交路径 | 输出节选 |
| --- | --- |
| `evidence/us10/backend-d-fifth.txt` | [查看](#us10-backend-d-fifth) |
| `evidence/us10/backend-d-final.txt` | [查看](#us10-backend-d-final) |
| `evidence/us10/backend-d-first.txt` | [查看](#us10-backend-d-first) |
| `evidence/us10/backend-d-fourth.txt` | [查看](#us10-backend-d-fourth) |
| `evidence/us10/backend-d-second.txt` | [查看](#us10-backend-d-second) |
| `evidence/us10/backend-d-third.txt` | [查看](#us10-backend-d-third) |
| `evidence/us10/backend-regression.txt` | [查看](#us10-backend-regression) |
| `evidence/us10/final-backend-regression.txt` | [查看](#us10-final-backend-regression) |
| `evidence/us10/final-frontend-build.txt` | [查看](#us10-final-frontend-build) |
| `evidence/us10/final-frontend-regression.txt` | [查看](#us10-final-frontend-regression) |
| `evidence/us10/followup-backend-d-first.txt` | [查看](#us10-followup-backend-d-first) |
| `evidence/us10/followup-frontend-d-first.txt` | [查看](#us10-followup-frontend-d-first) |
| `evidence/us10/frontend-build.txt` | [查看](#us10-frontend-build) |
| `evidence/us10/frontend-d-final.txt` | [查看](#us10-frontend-d-final) |
| `evidence/us10/frontend-d-first.txt` | [查看](#us10-frontend-d-first) |
| `evidence/us10/frontend-regression.txt` | [查看](#us10-frontend-regression) |
| `evidence/us10/isolated-vite-config.txt` | [查看](#us10-isolated-vite-config) |
| `evidence/us10/mysql-default-disabled.txt` | [查看](#us10-mysql-default-disabled) |
| `evidence/us10/mysql-initialize.txt` | [查看](#us10-mysql-initialize) |
| `evidence/us10/mysql-server.txt` | [查看](#us10-mysql-server) |
| `evidence/us10/mysql-shutdown.txt` | [查看](#us10-mysql-shutdown) |
| `evidence/us10/review-fix-backend.txt` | [查看](#us10-review-fix-backend) |
| `evidence/us10/review-fix-frontend-final.txt` | [查看](#us10-review-fix-frontend-final) |
| `evidence/us10/review-fix-mysql-shutdown.txt` | [查看](#us10-review-fix-mysql-shutdown) |
| `evidence/us10/review-fix-mysql.txt` | [查看](#us10-review-fix-mysql) |
| `evidence/experiment-a/y/tests/organizer-backend-package.txt` | [查看](#experiment-a-y-tests-organizer-backend-package) |

<a id="us10-backend-d-fifth"></a>

## evidence/us10/backend-d-fifth.txt

- 原SHA-256：`299294c5abba776630a47becea84f972ed9d89d502792a513e4c9a4f889ddc7c`
- 原大小：2496字节；共108行。
- 本页保留：108行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: 
L4: [INFO] 
L5: 
L6: 
L7: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L8: 
L9: 
L10: [INFO] Building lab-share-auth 1.0.0
L11: 
L12: 
L13: [INFO]   from pom.xml
L14: 
L15: 
L16: [INFO] --------------------------------[ jar ]---------------------------------
L17: 
L18: 
L19: [INFO] 
L20: 
L21: 
L22: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L23: 
L24: 
L25: [INFO] Copying 1 resource from src\main\resources to target\classes
L26: 
L27: 
L28: [INFO] Copying 3 resources from src\main\resources to target\classes
L29: 
L30: 
L31: [INFO] 
L32: 
L33: 
L34: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L35: 
L36: 
L37: [INFO] Nothing to compile - all classes are up to date.
L38: 
L39: 
L40: [INFO] 
L41: 
L42: 
L43: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L44: 
L45: 
L46: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L47: 
L48: 
L49: [INFO] 
L50: 
L51: 
L52: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L53: 
L54: 
L55: [INFO] Nothing to compile - all classes are up to date.
L56: 
L57: 
L58: [INFO] 
L59: 
L60: 
L61: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L62: 
L63: 
L64: [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
L65: 
L66: 
L67: [WARNING] The POM for org.junit.platform:junit-platform-launcher:jar:1.10.5 is missing, no dependency information available
L68: 
L69: 
L70: [INFO] ------------------------------------------------------------------------
L71: 
L72: 
L73: [INFO] BUILD FAILURE
L74: 
L75: 
L76: [INFO] ------------------------------------------------------------------------
L77: 
L78: 
L79: [INFO] Total time:  1.997 s
L80: 
L81: 
L82: [INFO] Finished at: 2026-11-25T14:52:09+08:00
L83: 
L84: 
L85: [INFO] ------------------------------------------------------------------------
L86: 
L87: 
L88: [ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.2.5:test (default-test) on project lab-share-auth: The following artifacts could not be resolved: org.junit.platform:junit-platform-launcher:jar:1.10.5 (absent): Cannot access aliyun-central (https://maven.aliyun.com/repository/public) in offline mode and the artifact org.junit.platform:junit-platform-launcher:jar:1.10.5 has not been downloaded from it before. -> [Help 1]
L89: 
L90: 
L91: [ERROR] 
L92: 
L93: 
L94: [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
L95: 
L96: 
L97: [ERROR] Re-run Maven using the -X switch to enable full debug logging.
L98: 
L99: 
L100: [ERROR] 
L101: 
L102: 
L103: [ERROR] For more information about the errors and possible solutions, please read the following articles:
L104: 
L105: 
L106: [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
L107: 
L108: 
````


<a id="us10-backend-d-final"></a>

## evidence/us10/backend-d-final.txt

- 原SHA-256：`8ebafaf1ae87d797cfd7ed456ccc1cb5c4df636adb9d0dae997829f0c0ba07ff`
- 原大小：418003字节；共8940行。
- 本页保留：7行（结果及时间节选）。

````text
L130: 2026-11-25T14:54:23.126+08:00  INFO 30544 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Starting UsageIntegrationTest using Java 17.0.21 with PID 30544 (started by xsy in D:\BMAD-Team-Project\backend)
L3841: 2026-11-25T14:54:30.956+08:00  INFO 30544 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Started UsageIntegrationTest in 8.042 seconds (process running for 8.868)
L8905: [INFO] Tests run: 32, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 10.58 s -- in com.lab.share.auth.usage.UsageIntegrationTest
L8917: [INFO] Tests run: 32, Failures: 0, Errors: 0, Skipped: 0
L8926: [INFO] BUILD SUCCESS
L8932: [INFO] Total time:  17.781 s
L8935: [INFO] Finished at: 2026-11-25T14:54:33+08:00
````


<a id="us10-backend-d-first"></a>

## evidence/us10/backend-d-first.txt

- 原SHA-256：`ccebcf131141789571741cdda98fc3d87dff75012dbaaa4f7a1d89879c63eade`
- 原大小：2054字节；共48行。
- 本页保留：48行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: 
L4: [INFO] Artifact org.springframework.boot:spring-boot-starter-parent:pom:3.3.5 is present in the local repository, but cached from a remote repository ID that is unavailable in current build context, verifying that is downloadable from [central (https://repo.maven.apache.org/maven2, default, releases)]
L5: 
L6: 
L7: [ERROR] [ERROR] Some problems were encountered while processing the POMs:
L8: 
L9: 
L10: [FATAL] Non-resolvable parent POM for com.lab:lab-share-auth:1.0.0: The following artifacts could not be resolved: org.springframework.boot:spring-boot-starter-parent:pom:3.3.5 (present, but unavailable): Cannot access central (https://repo.maven.apache.org/maven2) in offline mode and the artifact org.springframework.boot:spring-boot-starter-parent:pom:3.3.5 has not been downloaded from it before. and 'parent.relativePath' points at wrong local POM @ line 5, column 11
L11: 
L12: 
L13:  @ 
L14: 
L15: 
L16: [ERROR] The build could not read 1 project -> [Help 1]
L17: 
L18: 
L19: [ERROR]   
L20: 
L21: 
L22: [ERROR]   The project com.lab:lab-share-auth:1.0.0 (D:\BMAD-Team-Project\backend\pom.xml) has 1 error
L23: 
L24: 
L25: [ERROR]     Non-resolvable parent POM for com.lab:lab-share-auth:1.0.0: The following artifacts could not be resolved: org.springframework.boot:spring-boot-starter-parent:pom:3.3.5 (present, but unavailable): Cannot access central (https://repo.maven.apache.org/maven2) in offline mode and the artifact org.springframework.boot:spring-boot-starter-parent:pom:3.3.5 has not been downloaded from it before. and 'parent.relativePath' points at wrong local POM @ line 5, column 11 -> [Help 2]
L26: 
L27: 
L28: [ERROR] 
L29: 
L30: 
L31: [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
L32: 
L33: 
L34: [ERROR] Re-run Maven using the -X switch to enable full debug logging.
L35: 
L36: 
L37: [ERROR] 
L38: 
L39: 
L40: [ERROR] For more information about the errors and possible solutions, please read the following articles:
L41: 
L42: 
L43: [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/ProjectBuildingException
L44: 
L45: 
L46: [ERROR] [Help 2] http://cwiki.apache.org/confluence/display/MAVEN/UnresolvableModelException
L47: 
L48: 
````


<a id="us10-backend-d-fourth"></a>

## evidence/us10/backend-d-fourth.txt

- 原SHA-256：`e2393f85c6b74598d6dd15eef36e28f10e6eabfb7540c33b82a1900d0ff13888`
- 原大小：2941字节；共111行。
- 本页保留：111行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: 
L4: [INFO] 
L5: 
L6: 
L7: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L8: 
L9: 
L10: [INFO] Building lab-share-auth 1.0.0
L11: 
L12: 
L13: [INFO]   from pom.xml
L14: 
L15: 
L16: [INFO] --------------------------------[ jar ]---------------------------------
L17: 
L18: 
L19: [INFO] 
L20: 
L21: 
L22: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L23: 
L24: 
L25: [INFO] Copying 1 resource from src\main\resources to target\classes
L26: 
L27: 
L28: [INFO] Copying 3 resources from src\main\resources to target\classes
L29: 
L30: 
L31: [INFO] 
L32: 
L33: 
L34: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L35: 
L36: 
L37: [INFO] Nothing to compile - all classes are up to date.
L38: 
L39: 
L40: [INFO] 
L41: 
L42: 
L43: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L44: 
L45: 
L46: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L47: 
L48: 
L49: [INFO] 
L50: 
L51: 
L52: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L53: 
L54: 
L55: [INFO] Nothing to compile - all classes are up to date.
L56: 
L57: 
L58: [INFO] 
L59: 
L60: 
L61: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L62: 
L63: 
L64: [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
L65: 
L66: 
L67: Downloading from aliyun-central: https://repo.maven.apache.org/maven2/org/apache/maven/surefire/surefire-junit-platform/3.2.5/surefire-junit-platform-3.2.5.pom
L68: 
L69: 
L70: Downloading from aliyun-central: https://repo.maven.apache.org/maven2/org/apache/maven/surefire/surefire-junit-platform/3.2.5/surefire-junit-platform-3.2.5.jar
L71: 
L72: 
L73: [INFO] ------------------------------------------------------------------------
L74: 
L75: 
L76: [INFO] BUILD FAILURE
L77: 
L78: 
L79: [INFO] ------------------------------------------------------------------------
L80: 
L81: 
L82: [INFO] Total time:  1.942 s
L83: 
L84: 
L85: [INFO] Finished at: 2026-11-25T14:50:21+08:00
L86: 
L87: 
L88: [INFO] ------------------------------------------------------------------------
L89: 
L90: 
L91: [ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.2.5:test (default-test) on project lab-share-auth: Failed to collect dependencies at org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5: Failed to read artifact descriptor for org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5: The following artifacts could not be resolved: org.apache.maven.surefire:surefire-junit-platform:pom:3.2.5 (absent): Could not transfer artifact org.apache.maven.surefire:surefire-junit-platform:pom:3.2.5 from/to aliyun-central (https://repo.maven.apache.org/maven2): ��������е������ֹ��һ���ѽ��������ӡ� -> [Help 1]
L92: 
L93: 
L94: [ERROR] 
L95: 
L96: 
L97: [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
L98: 
L99: 
L100: [ERROR] Re-run Maven using the -X switch to enable full debug logging.
L101: 
L102: 
L103: [ERROR] 
L104: 
L105: 
L106: [ERROR] For more information about the errors and possible solutions, please read the following articles:
L107: 
L108: 
L109: [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
L110: 
L111: 
````


<a id="us10-backend-d-second"></a>

## evidence/us10/backend-d-second.txt

- 原SHA-256：`69094fea419301c87160efd0b8b8b670659b4bd3af234038a21a8838af138f47`
- 原大小：3092字节；共120行。
- 本页保留：120行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: 
L4: [INFO] 
L5: 
L6: 
L7: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L8: 
L9: 
L10: [INFO] Building lab-share-auth 1.0.0
L11: 
L12: 
L13: [INFO]   from pom.xml
L14: 
L15: 
L16: [INFO] --------------------------------[ jar ]---------------------------------
L17: 
L18: 
L19: [INFO] 
L20: 
L21: 
L22: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L23: 
L24: 
L25: [INFO] Copying 1 resource from src\main\resources to target\classes
L26: 
L27: 
L28: [INFO] Copying 3 resources from src\main\resources to target\classes
L29: 
L30: 
L31: [INFO] 
L32: 
L33: 
L34: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L35: 
L36: 
L37: [INFO] Recompiling the module because of changed source code.
L38: 
L39: 
L40: [INFO] Compiling 34 source files with javac [debug parameters release 17] to target\classes
L41: 
L42: 
L43: [INFO] /D:/BMAD-Team-Project/backend/src/main/java/com/lab/share/auth/reservation/ReservationService.java: ĳЩ�����ļ�ʹ�û򸲸����ѹ�ʱ�� API��
L44: 
L45: 
L46: [INFO] /D:/BMAD-Team-Project/backend/src/main/java/com/lab/share/auth/reservation/ReservationService.java: �й���ϸ��Ϣ, ��ʹ�� -Xlint:deprecation ���±��롣
L47: 
L48: 
L49: [INFO] 
L50: 
L51: 
L52: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L53: 
L54: 
L55: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L56: 
L57: 
L58: [INFO] 
L59: 
L60: 
L61: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L62: 
L63: 
L64: [INFO] Recompiling the module because of changed dependency.
L65: 
L66: 
L67: [INFO] Compiling 6 source files with javac [debug parameters release 17] to target\test-classes
L68: 
L69: 
L70: [INFO] 
L71: 
L72: 
L73: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L74: 
L75: 
L76: [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
L77: 
L78: 
L79: [WARNING] The POM for org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5 is missing, no dependency information available
L80: 
L81: 
L82: [INFO] ------------------------------------------------------------------------
L83: 
L84: 
L85: [INFO] BUILD FAILURE
L86: 
L87: 
L88: [INFO] ------------------------------------------------------------------------
L89: 
L90: 
L91: [INFO] Total time:  31.839 s
L92: 
L93: 
L94: [INFO] Finished at: 2026-11-25T14:47:34+08:00
L95: 
L96: 
L97: [INFO] ------------------------------------------------------------------------
L98: 
L99: 
L100: [ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.2.5:test (default-test) on project lab-share-auth: The following artifacts could not be resolved: org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5 (absent): Cannot access aliyun-central (https://maven.aliyun.com/repository/public) in offline mode and the artifact org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5 has not been downloaded from it before. -> [Help 1]
L101: 
L102: 
L103: [ERROR] 
L104: 
L105: 
L106: [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
L107: 
L108: 
L109: [ERROR] Re-run Maven using the -X switch to enable full debug logging.
L110: 
L111: 
L112: [ERROR] 
L113: 
L114: 
L115: [ERROR] For more information about the errors and possible solutions, please read the following articles:
L116: 
L117: 
L118: [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
L119: 
L120: 
````


<a id="us10-backend-d-third"></a>

## evidence/us10/backend-d-third.txt

- 原SHA-256：`796e7e0a3dc5392eb0dd5b8be13171de5378395fa71520c8d07922402dda2b42`
- 原大小：2959字节；共111行。
- 本页保留：111行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: 
L4: [INFO] 
L5: 
L6: 
L7: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L8: 
L9: 
L10: [INFO] Building lab-share-auth 1.0.0
L11: 
L12: 
L13: [INFO]   from pom.xml
L14: 
L15: 
L16: [INFO] --------------------------------[ jar ]---------------------------------
L17: 
L18: 
L19: [INFO] 
L20: 
L21: 
L22: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L23: 
L24: 
L25: [INFO] Copying 1 resource from src\main\resources to target\classes
L26: 
L27: 
L28: [INFO] Copying 3 resources from src\main\resources to target\classes
L29: 
L30: 
L31: [INFO] 
L32: 
L33: 
L34: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L35: 
L36: 
L37: [INFO] Nothing to compile - all classes are up to date.
L38: 
L39: 
L40: [INFO] 
L41: 
L42: 
L43: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L44: 
L45: 
L46: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L47: 
L48: 
L49: [INFO] 
L50: 
L51: 
L52: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L53: 
L54: 
L55: [INFO] Nothing to compile - all classes are up to date.
L56: 
L57: 
L58: [INFO] 
L59: 
L60: 
L61: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L62: 
L63: 
L64: [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
L65: 
L66: 
L67: Downloading from aliyun-central: https://maven.aliyun.com/repository/public/org/apache/maven/surefire/surefire-junit-platform/3.2.5/surefire-junit-platform-3.2.5.pom
L68: 
L69: 
L70: Downloading from aliyun-central: https://maven.aliyun.com/repository/public/org/apache/maven/surefire/surefire-junit-platform/3.2.5/surefire-junit-platform-3.2.5.jar
L71: 
L72: 
L73: [INFO] ------------------------------------------------------------------------
L74: 
L75: 
L76: [INFO] BUILD FAILURE
L77: 
L78: 
L79: [INFO] ------------------------------------------------------------------------
L80: 
L81: 
L82: [INFO] Total time:  3.074 s
L83: 
L84: 
L85: [INFO] Finished at: 2026-11-25T14:48:50+08:00
L86: 
L87: 
L88: [INFO] ------------------------------------------------------------------------
L89: 
L90: 
L91: [ERROR] Failed to execute goal org.apache.maven.plugins:maven-surefire-plugin:3.2.5:test (default-test) on project lab-share-auth: Failed to collect dependencies at org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5: Failed to read artifact descriptor for org.apache.maven.surefire:surefire-junit-platform:jar:3.2.5: The following artifacts could not be resolved: org.apache.maven.surefire:surefire-junit-platform:pom:3.2.5 (absent): Could not transfer artifact org.apache.maven.surefire:surefire-junit-platform:pom:3.2.5 from/to aliyun-central (https://maven.aliyun.com/repository/public): ��������е������ֹ��һ���ѽ��������ӡ� -> [Help 1]
L92: 
L93: 
L94: [ERROR] 
L95: 
L96: 
L97: [ERROR] To see the full stack trace of the errors, re-run Maven with the -e switch.
L98: 
L99: 
L100: [ERROR] Re-run Maven using the -X switch to enable full debug logging.
L101: 
L102: 
L103: [ERROR] 
L104: 
L105: 
L106: [ERROR] For more information about the errors and possible solutions, please read the following articles:
L107: 
L108: 
L109: [ERROR] [Help 1] http://cwiki.apache.org/confluence/display/MAVEN/MojoExecutionException
L110: 
L111: 
````


<a id="us10-backend-regression"></a>

## evidence/us10/backend-regression.txt

- 原SHA-256：`a61838f18168d6357dab2f901e5d78e02abab179908eb687f9c91b7e86f9da0c`
- 原大小：3013775字节；共59286行。
- 本页保留：22行（结果及时间节选）。

````text
L130: 2026-11-25T14:58:00.641+08:00  INFO 20676 --- [           main] c.lab.share.auth.AccountIntegrationTest  : Starting AccountIntegrationTest using Java 17.0.21 with PID 20676 (started by xsy in D:\BMAD-Team-Project\backend)
L3817: 2026-11-25T14:58:07.340+08:00  INFO 20676 --- [           main] c.lab.share.auth.AccountIntegrationTest  : Started AccountIntegrationTest in 6.957 seconds (process running for 8.156)
L5476: [INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 11.32 s -- in com.lab.share.auth.AccountIntegrationTest
L5548: 2026-11-25T14:58:11.380+08:00  INFO 20676 --- [           main] c.l.s.a.e.EquipmentIntegrationTest       : Starting EquipmentIntegrationTest using Java 17.0.21 with PID 20676 (started by xsy in D:\BMAD-Team-Project\backend)
L9214: 2026-11-25T14:58:12.169+08:00  INFO 20676 --- [           main] c.l.s.a.e.EquipmentIntegrationTest       : Started EquipmentIntegrationTest in 0.817 seconds (process running for 12.985)
L10507: [INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.502 s -- in com.lab.share.auth.equipment.EquipmentIntegrationTest
L10579: 2026-11-25T14:58:12.877+08:00  INFO 20676 --- [           main] a.r.ReservationAdminQueryIntegrationTest : Starting ReservationAdminQueryIntegrationTest using Java 17.0.21 with PID 20676 (started by xsy in D:\BMAD-Team-Project\backend)
L14245: 2026-11-25T14:58:13.503+08:00  INFO 20676 --- [           main] a.r.ReservationAdminQueryIntegrationTest : Started ReservationAdminQueryIntegrationTest in 0.657 seconds (process running for 14.319)
L16123: [INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.015 s -- in com.lab.share.auth.reservation.ReservationAdminQueryIntegrationTest
L16195: 2026-11-25T14:58:13.869+08:00  INFO 20676 --- [           main] c.l.s.a.r.ReservationIntegrationTest     : Starting ReservationIntegrationTest using Java 17.0.21 with PID 20676 (started by xsy in D:\BMAD-Team-Project\backend)
L19861: 2026-11-25T14:58:15.708+08:00  INFO 20676 --- [           main] c.l.s.a.r.ReservationIntegrationTest     : Started ReservationIntegrationTest in 1.855 seconds (process running for 16.523)
L37165: [INFO] Tests run: 37, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.197 s -- in com.lab.share.auth.reservation.ReservationIntegrationTest
L37237: 2026-11-25T14:58:18.104+08:00  INFO 20676 --- [           main] l.s.a.r.ReservationReviewIntegrationTest : Starting ReservationReviewIntegrationTest using Java 17.0.21 with PID 20676 (started by xsy in D:\BMAD-Team-Project\backend)
L40903: 2026-11-25T14:58:19.502+08:00  INFO 20676 --- [           main] l.s.a.r.ReservationReviewIntegrationTest : Started ReservationReviewIntegrationTest in 1.447 seconds (process running for 20.318)
L50320: [INFO] Tests run: 30, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.538 s -- in com.lab.share.auth.reservation.ReservationReviewIntegrationTest
L50395: 2026-11-25T14:58:20.636+08:00  INFO 20676 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Starting UsageIntegrationTest using Java 17.0.21 with PID 20676 (started by xsy in D:\BMAD-Team-Project\backend)
L54076: 2026-11-25T14:58:21.625+08:00  INFO 20676 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Started UsageIntegrationTest in 1.017 seconds (process running for 22.44)
L59251: [INFO] Tests run: 33, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.417 s -- in com.lab.share.auth.usage.UsageIntegrationTest
L59263: [INFO] Tests run: 128, Failures: 0, Errors: 0, Skipped: 0
L59272: [INFO] BUILD SUCCESS
L59278: [INFO] Total time:  31.316 s
L59281: [INFO] Finished at: 2026-11-25T14:58:23+08:00
````


<a id="us10-final-backend-regression"></a>

## evidence/us10/final-backend-regression.txt

- 原SHA-256：`a35b4a3d961a7f2e1daf882733e3497ffcb96ae9ff2aaa04f891a5dacf520ed7`
- 原大小：2964241字节；共19789行。
- 本页保留：23行（结果及时间节选）。

````text
L40: 2026-11-25T15:29:10.734+08:00  INFO 31016 --- [           main] c.lab.share.auth.AccountIntegrationTest  : Starting AccountIntegrationTest using Java 17.0.21 with PID 31016 (started by xsy in D:\BMAD-Team-Project\backend)
L1269: 2026-11-25T15:29:17.227+08:00  INFO 31016 --- [           main] c.lab.share.auth.AccountIntegrationTest  : Started AccountIntegrationTest in 6.787 seconds (process running for 7.831)
L1822: [INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 11.56 s -- in com.lab.share.auth.AccountIntegrationTest
L1846: 2026-11-25T15:29:21.671+08:00  INFO 31016 --- [           main] c.l.s.a.e.EquipmentIntegrationTest       : Starting EquipmentIntegrationTest using Java 17.0.21 with PID 31016 (started by xsy in D:\BMAD-Team-Project\backend)
L3068: 2026-11-25T15:29:22.390+08:00  INFO 31016 --- [           main] c.l.s.a.e.EquipmentIntegrationTest       : Started EquipmentIntegrationTest in 0.747 seconds (process running for 12.994)
L3499: [INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.551 s -- in com.lab.share.auth.equipment.EquipmentIntegrationTest
L3523: 2026-11-25T15:29:23.217+08:00  INFO 31016 --- [           main] a.r.ReservationAdminQueryIntegrationTest : Starting ReservationAdminQueryIntegrationTest using Java 17.0.21 with PID 31016 (started by xsy in D:\BMAD-Team-Project\backend)
L4745: 2026-11-25T15:29:23.921+08:00  INFO 31016 --- [           main] a.r.ReservationAdminQueryIntegrationTest : Started ReservationAdminQueryIntegrationTest in 0.73 seconds (process running for 14.524)
L5371: [INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.138 s -- in com.lab.share.auth.reservation.ReservationAdminQueryIntegrationTest
L5395: 2026-11-25T15:29:24.340+08:00  INFO 31016 --- [           main] c.l.s.a.r.ReservationIntegrationTest     : Starting ReservationIntegrationTest using Java 17.0.21 with PID 31016 (started by xsy in D:\BMAD-Team-Project\backend)
L6617: 2026-11-25T15:29:26.177+08:00  INFO 31016 --- [           main] c.l.s.a.r.ReservationIntegrationTest     : Started ReservationIntegrationTest in 1.857 seconds (process running for 16.78)
L12385: [INFO] Tests run: 37, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.235 s -- in com.lab.share.auth.reservation.ReservationIntegrationTest
L12409: 2026-11-25T15:29:28.596+08:00  INFO 31016 --- [           main] l.s.a.r.ReservationReviewIntegrationTest : Starting ReservationReviewIntegrationTest using Java 17.0.21 with PID 31016 (started by xsy in D:\BMAD-Team-Project\backend)
L13631: 2026-11-25T15:29:29.997+08:00  INFO 31016 --- [           main] l.s.a.r.ReservationReviewIntegrationTest : Started ReservationReviewIntegrationTest in 1.437 seconds (process running for 20.601)
L16770: [INFO] Tests run: 30, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.331 s -- in com.lab.share.auth.reservation.ReservationReviewIntegrationTest
L16795: 2026-11-25T15:29:30.931+08:00  INFO 31016 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Starting UsageIntegrationTest using Java 17.0.21 with PID 31016 (started by xsy in D:\BMAD-Team-Project\backend)
L18022: 2026-11-25T15:29:32.037+08:00  INFO 31016 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Started UsageIntegrationTest in 1.128 seconds (process running for 22.64)
L19776: [INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.165 s -- in com.lab.share.auth.usage.UsageIntegrationTest
L19778: [WARNING] Tests run: 7, Failures: 0, Errors: 0, Skipped: 7, Time elapsed: 0.001 s -- in com.lab.share.auth.usage.UsageMySqlTest
L19782: [WARNING] Tests run: 136, Failures: 0, Errors: 0, Skipped: 7
L19785: [INFO] BUILD SUCCESS
L19787: [INFO] Total time:  26.173 s
L19788: [INFO] Finished at: 2026-11-25T15:29:33+08:00
````


<a id="us10-final-frontend-build"></a>

## evidence/us10/final-frontend-build.txt

- 原SHA-256：`e88b3d458848c49f38efa99acd5d691c023e1164d737f0243d08564807112778`
- 原大小：1886字节；共30行。
- 本页保留：30行（全部输出）。

````text
L1: 
L2: > lab-share-auth-frontend@1.0.0 build
L3: > vue-tsc -b && vite build --configLoader native
L4: 
L5: vite v6.4.6 building for production...
L6: transforming...
L7: ✓ 1674 modules transformed.
L8: rendering chunks...
L9: computing gzip size...
L10: dist/index.html                                       0.42 kB │ gzip:  0.33 kB
L11: dist/assets/UsageRegistrationView-g0xtH81w.css        0.61 kB │ gzip:  0.30 kB
L12: dist/assets/index-C7G9gFvI.css                       11.47 kB │ gzip:  3.24 kB
L13: dist/assets/equipment-3ufEgA7P.js                     0.52 kB │ gzip:  0.32 kB
L14: dist/assets/lock-keyhole-CxaDpFyR.js                  0.72 kB │ gzip:  0.39 kB
L15: dist/assets/time-BVqg6Ig6.js                          0.75 kB │ gzip:  0.49 kB
L16: dist/assets/reservation-Blw1mVyl.js                   0.76 kB │ gzip:  0.49 kB
L17: dist/assets/EquipmentListView-BZzwrf_T.js             2.51 kB │ gzip:  1.35 kB
L18: dist/assets/LoginView-DNgerYsY.js                     2.68 kB │ gzip:  1.46 kB
L19: dist/assets/EquipmentFormView-DHVryAt0.js             2.80 kB │ gzip:  1.37 kB
L20: dist/assets/AdminReservationsView-BtNVZzdM.js         2.86 kB │ gzip:  1.39 kB
L21: dist/assets/RegisterView-IoZ3FQyV.js                  3.16 kB │ gzip:  1.66 kB
L22: dist/assets/AdminReservationManageView--KjvtCLS.js    3.66 kB │ gzip:  1.80 kB
L23: dist/assets/UserManagementView-DJHnCCqc.js            4.30 kB │ gzip:  1.92 kB
L24: dist/assets/ProfileView-Kbuy4-h7.js                   4.32 kB │ gzip:  1.97 kB
L25: dist/assets/useReservationReview-BQ_DiE99.js          4.70 kB │ gzip:  1.90 kB
L26: dist/assets/EquipmentDetailView--xoLMhKp.js           4.90 kB │ gzip:  2.32 kB
L27: dist/assets/UsageRegistrationView-6CAkXze8.js         5.30 kB │ gzip:  2.53 kB
L28: dist/assets/MyReservationsView-CriP88ht.js            6.03 kB │ gzip:  2.51 kB
L29: dist/assets/index-CYoP03xo.js                       172.94 kB │ gzip: 65.62 kB
L30: ✓ built in 2.15s
````


<a id="us10-final-frontend-regression"></a>

## evidence/us10/final-frontend-regression.txt

- 原SHA-256：`1f712b4933c4984e93defcdf0b06c140a5f2299fc0768d03afb04001dc8bce03`
- 原大小：10993字节；共159行。
- 本页保留：159行（全部输出）。

````text
L1: 
L2: > lab-share-auth-frontend@1.0.0 test
L3: > node --test tests/time.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/equipment-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/reservation-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/admin-reservations-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/admin-reservation-manage-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/usage-ui.test.mjs
L4: 
L5: ✔ Shanghai date crosses UTC day independently of host timezone (13.2394ms)
L6: ✔ seven inclusive booking dates cross month and year (1.0424ms)
L7: ✔ slot labels and UTC times display in Shanghai (0.691ms)
L8: ✔ Shanghai slot range includes date and end time (0.3462ms)
L9: ℹ tests 4
L10: ℹ suites 0
L11: ℹ pass 4
L12: ℹ fail 0
L13: ℹ cancelled 0
L14: ℹ skipped 0
L15: ℹ todo 0
L16: ℹ duration_ms 125.3019
L17: (node:33028) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L18: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L19: (Use `node --trace-warnings ...` to show where the warning was created)
L20: [Vue Router warn]: No match found for location with path "/equipment"
L21: [Vue Router warn]: No match found for location with path "/equipment"
L22: (node:33028) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L23: (node:33028) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L24: (node:33028) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L25: ✔ directory exposes filters and only admins see create (11.3736ms)
L26: ✔ create form renders bounded editable fields (2.0832ms)
L27: ✔ six equipment API calls use exact contract paths and payloads (0.7171ms)
L28: ✔ reservation API uses the US-07 contract path and payload (9.858ms)
L29: ✔ purpose unicode count — 200 emojis allowed, 201 rejected (0.192ms)
L30: ✔ purpose unicode count — 199 bmp + 1 emoji = 200 codepoints allowed (0.1024ms)
L31: ✔ purpose unicode count — 200 chinese allowed, 201 rejected (0.0791ms)
L32: ✔ purpose unicode count — trims whitespace before codepoint check (0.084ms)
L33: ✔ purpose unicode count — 超长 purpose blocks POST before it is sent (0.4933ms)
L34: ✔ availability renders exactly 24 Shanghai slots with accessible state text (36.7699ms)
L35: ℹ tests 10
L36: ℹ suites 0
L37: ℹ pass 10
L38: ℹ fail 0
L39: ℹ cancelled 0
L40: ℹ skipped 0
L41: ℹ todo 0
L42: ℹ duration_ms 680.6923
L43: (node:28096) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L44: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L45: (Use `node --trace-warnings ...` to show where the warning was created)
L46: (node:28096) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L47: (node:28096) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L48: (node:28096) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L49: ✔ exposes exactly five real reservation statuses and no sixth status (1.9441ms)
L50: ✔ reuses the documented reservation endpoints without sending a status filter (0.6619ms)
L51: ✔ loads the reservation list with Shanghai dates, purposes and status labels (101.9942ms)
L52: ✔ filters by all and by each of the five statuses (600.3596ms)
L53: ✔ shows empty states for no reservations and for an empty filter result (264.3943ms)
L54: ✔ opens a reservation detail with full Shanghai time, purpose and status (191.0793ms)
L55: ✔ shows cancel only for future PENDING and APPROVED reservations (91.3554ms)
L56: ✔ hides cancel from administrators but keeps details (109.3977ms)
L57: ✔ asks for confirmation with equipment, time and purpose before posting (213.3941ms)
L58: ✔ cancels only after confirmation and reloads the list (231.2633ms)
L59: ✔ reloads the open detail after a successful cancellation (313.7182ms)
L60: ✔ refetches server state after a 409 conflict (247.0834ms)
L61: ✔ handles 403, 404 and network errors without dropping existing rows (743.1344ms)
L62: ✔ prevents duplicate cancellation submissions (356.2007ms)
L63: ✔ shows the rejection reason in detail only for rejected reservations (314.123ms)
L64: ℹ tests 15
L65: ℹ suites 0
L66: ℹ pass 15
L67: ℹ fail 0
L68: ℹ cancelled 0
L69: ℹ skipped 0
L70: ℹ todo 0
L71: ℹ duration_ms 5084.9795
L72: (node:47540) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L73: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L74: (Use `node --trace-warnings ...` to show where the warning was created)
L75: (node:47540) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L76: (node:47540) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L77: (node:47540) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L78: ✔ exposes pending list and review endpoints with the documented methods (4.4681ms)
L79: ✔ loads the pending list with equipment, applicant, time and purpose (97.038ms)
L80: ✔ shows an empty state when there are no pending reservations (71.7388ms)
L81: ✔ asks for approval confirmation before sending the request (264.0264ms)
L82: ✔ approves after confirmation and reloads the pending list (249.074ms)
L83: ✔ validates the reject reason with Unicode code point boundaries (337.607ms)
L84: ✔ rejects with a valid reason and reloads the pending list (340.7406ms)
L85: ✔ refetches the pending list after a 409 conflict (249.198ms)
L86: ✔ handles 403, 404 and network errors without losing existing rows (747.0056ms)
L87: ✔ prevents duplicate review submissions while a request is in flight (320.1856ms)
L88: ℹ tests 10
L89: ℹ suites 0
L90: ℹ pass 10
L91: ℹ fail 0
L92: ℹ cancelled 0
L93: ℹ skipped 0
L94: ℹ todo 0
L95: ℹ duration_ms 4074.7183
L96: (node:20196) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L97: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L98: (Use `node --trace-warnings ...` to show where the warning was created)
L99: (node:20196) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L100: (node:20196) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L101: (node:20196) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L102: ✔ loads all reservations by default with equipment, applicant, time and status (114.3659ms)
L103: ✔ filters by each of the five statuses through the documented query parameter (471.2179ms)
L104: ✔ shows approval actions only for pending reservations (80.5737ms)
L105: ✔ shows the rejection reason only for rejected reservations (124.0037ms)
L106: ✔ asks for approval confirmation before sending the request (261.4308ms)
L107: ✔ approves after confirmation and reloads the list (244.2829ms)
L108: ✔ validates the reject reason and reloads after a successful rejection (624.4739ms)
L109: [Vue Router warn]: No match found for location with path "/profile"
L110: [Vue Router warn]: No match found for location with path "/equipment"
L111: [Vue Router warn]: No match found for location with path "/usage"
L112: ✔ refetches after 409 and reports 403, 404 and network errors (994.9573ms)
L113: [Vue Router warn]: No match found for location with path "/profile"
L114: [Vue Router warn]: No match found for location with path "/system/user"
L115: [Vue Router warn]: No match found for location with path "/equipment"
L116: ✔ shows the management entry only to administrators (185.2094ms)
L117: ✔ prevents duplicate review submissions while a request is in flight (327.1664ms)
L118: ℹ tests 10
L119: ℹ suites 0
L120: ℹ pass 10
L121: ℹ fail 0
L122: ℹ cancelled 0
L123: ℹ skipped 0
L124: ℹ todo 0
L125: ℹ duration_ms 5511.2087
L126: (node:41992) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L127: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L128: (Use `node --trace-warnings ...` to show where the warning was created)
L129: (node:41992) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L130: (node:41992) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L131: (node:41992) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L132: ✔ past approved reservations remain accessible, pending excluded (109.0274ms)
L133: ✔ refresh restores server in-use record (73.0546ms)
L134: ✔ completed record restores original notes and no write control (76.9359ms)
L135: ✔ failed query never appears unstarted and retry recovers (155.1234ms)
L136: ✔ lost start response recovers in-use from server (155.2612ms)
L137: ✔ lost finish response recovers completed and first notes (246.9652ms)
L138: ✔ failed write followed by failed recovery leaves unknown state (156.0299ms)
L139: ✔ duplicate clicks submit once and disable selector (125.3348ms)
L140: ✔ 1000 supplementary codepoints allowed, 1001 blocked (342.5848ms)
L141: ✔ empty notes are submitted as empty string (153.0355ms)
L142: ✔ selection is written to URL and reads status (153.8455ms)
L143: ✔ API preserves explicit null but rejects missing data or business failure (2.1764ms)
L144: ✔ route navigation during write cannot apply previous reservation response (307.0159ms)
L145: ✔ lookup and start use reservation ID while finish uses usage ID (217.5133ms)
L146: ✔ delayed router replacement immediately hides previous actionable usage (388.7918ms)
L147: ✔ late A GET success cannot overwrite B (326.772ms)
L148: ✔ late A GET failure cannot overwrite B (341.7697ms)
L149: ✔ A-B-A write recovery invalidates older GET success (511.5519ms)
L150: ✔ A-B-A write recovery invalidates older GET failure (498.7951ms)
L151: ✔ empty approved list and server start rules are explained (92.7662ms)
L152: ℹ tests 20
L153: ℹ suites 0
L154: ℹ pass 20
L155: ℹ fail 0
L156: ℹ cancelled 0
L157: ℹ skipped 0
L158: ℹ todo 0
L159: ℹ duration_ms 5924.778
````


<a id="us10-followup-backend-d-first"></a>

## evidence/us10/followup-backend-d-first.txt

- 原SHA-256：`675eb82b43702611344f5a23cfd1247c46480acc48d27e225610c848b2536e80`
- 原大小：425804字节；共3050行。
- 本页保留：7行（结果及时间节选）。

````text
L41: 2026-11-25T17:40:48.727+08:00  INFO 13660 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Starting UsageIntegrationTest using Java 17.0.21 with PID 13660 (started by xsy in D:\BMAD-Team-Project\backend)
L1278: 2026-11-25T17:40:58.371+08:00  INFO 13660 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Started UsageIntegrationTest in 9.922 seconds (process running for 11.08)
L3039: [INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 12.60 s -- in com.lab.share.auth.usage.UsageIntegrationTest
L3043: [INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0
L3046: [INFO] BUILD SUCCESS
L3048: [INFO] Total time:  35.060 s
L3049: [INFO] Finished at: 2026-11-25T17:41:00+08:00
````


<a id="us10-followup-frontend-d-first"></a>

## evidence/us10/followup-frontend-d-first.txt

- 原SHA-256：`7dd8d99f0ab8793e30497a670dd29512d9708c4bc46416f5fc68a874102bf6d6`
- 原大小：3608字节；共92行。
- 本页保留：92行（全部输出）。

````text
L1: (node:7432) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L2: 
L3: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L4: 
L5: (Use `node --trace-warnings ...` to show where the warning was created)
L6: 
L7: (node:7432) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L8: 
L9: (node:7432) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L10: 
L11: (node:7432) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L12: 
L13: ✔ ordinary user clicks production usage menu and reaches production page (483.1176ms)
L14: 
L15: ✔ ordinary user direct production route retains selected reservation (89.2692ms)
L16: 
L17: ✔ administrator has no usage menu in the actual App (79.1102ms)
L18: 
L19: ✔ production role guard redirects administrator direct access (91.0873ms)
L20: 
L21: ✔ production login guard redirects anonymous usage access (124.6248ms)
L22: 
L23: (node:14884) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L24: 
L25: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L26: 
L27: (Use `node --trace-warnings ...` to show where the warning was created)
L28: 
L29: (node:14884) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L30: 
L31: (node:14884) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L32: 
L33: (node:14884) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L34: 
L35: ✔ past approved reservations remain accessible, pending excluded (67.9857ms)
L36: 
L37: ✔ refresh restores server in-use record (97.41ms)
L38: 
L39: ✔ completed record restores original notes and no write control (78.1909ms)
L40: 
L41: ✔ failed query never appears unstarted and retry recovers (194.3064ms)
L42: 
L43: ✔ lost start response recovers in-use from server (156.0183ms)
L44: 
L45: ✔ lost finish response recovers completed and first notes (249.9276ms)
L46: 
L47: ✔ failed write followed by failed recovery leaves unknown state (168.0337ms)
L48: 
L49: ✔ duplicate clicks submit once and disable selector (234.4886ms)
L50: 
L51: ✔ 1000 supplementary codepoints allowed, 1001 blocked (310.0755ms)
L52: 
L53: ✔ empty notes are submitted as empty string (157.7627ms)
L54: 
L55: ✔ selection is written to URL and reads status (152.8003ms)
L56: 
L57: ✔ API preserves explicit null but rejects missing data or business failure (1.0916ms)
L58: 
L59: ✔ route navigation during write cannot apply previous reservation response (340.7013ms)
L60: 
L61: ✔ lookup and start use reservation ID while finish uses usage ID (230.4733ms)
L62: 
L63: ✔ delayed router replacement immediately hides previous actionable usage (269.8749ms)
L64: 
L65: ✔ late A GET success cannot overwrite B (348.2175ms)
L66: 
L67: ✔ late A GET failure cannot overwrite B (340.6301ms)
L68: 
L69: ✔ A-B-A write recovery invalidates older GET success (525.8904ms)
L70: 
L71: ✔ A-B-A write recovery invalidates older GET failure (513.2842ms)
L72: 
L73: ✔ empty approved list and server start rules are explained (92.9673ms)
L74: 
L75: ✔ refresh restores actual start and end in Shanghai across date boundary (139.2798ms)
L76: 
L77: ℹ tests 26
L78: 
L79: ℹ suites 0
L80: 
L81: ℹ pass 26
L82: 
L83: ℹ fail 0
L84: 
L85: ℹ cancelled 0
L86: 
L87: ℹ skipped 0
L88: 
L89: ℹ todo 0
L90: 
L91: ℹ duration_ms 26343.7585
L92: 
````


<a id="us10-frontend-build"></a>

## evidence/us10/frontend-build.txt

- 原SHA-256：`05e3a0fbb256c4662a1a39d2d35c1066314121492641ce75799dbfa9cec7f5a5`
- 原大小：1946字节；共90行。
- 本页保留：90行（全部输出）。

````text
L1: 
L2: 
L3: 
L4: > lab-share-auth-frontend@1.0.0 build
L5: 
L6: 
L7: > vue-tsc -b && vite build --configLoader native
L8: 
L9: 
L10: 
L11: 
L12: 
L13: vite v6.4.6 building for production...
L14: 
L15: 
L16: transforming...
L17: 
L18: 
L19: ✓ 1674 modules transformed.
L20: 
L21: 
L22: rendering chunks...
L23: 
L24: 
L25: computing gzip size...
L26: 
L27: 
L28: dist/index.html                                       0.42 kB │ gzip:  0.33 kB
L29: 
L30: 
L31: dist/assets/UsageRegistrationView-DL0_hiXx.css        0.61 kB │ gzip:  0.30 kB
L32: 
L33: 
L34: dist/assets/index-C7G9gFvI.css                       11.47 kB │ gzip:  3.24 kB
L35: 
L36: 
L37: dist/assets/equipment-C_vBBk5R.js                     0.52 kB │ gzip:  0.32 kB
L38: 
L39: 
L40: dist/assets/lock-keyhole-DXeX9Yqd.js                  0.72 kB │ gzip:  0.38 kB
L41: 
L42: 
L43: dist/assets/time-BVqg6Ig6.js                          0.75 kB │ gzip:  0.49 kB
L44: 
L45: 
L46: dist/assets/reservation-CE0FbOR3.js                   0.76 kB │ gzip:  0.49 kB
L47: 
L48: 
L49: dist/assets/EquipmentListView-BMK4AFJI.js             2.51 kB │ gzip:  1.35 kB
L50: 
L51: 
L52: dist/assets/LoginView-lArK-zeO.js                     2.68 kB │ gzip:  1.46 kB
L53: 
L54: 
L55: dist/assets/EquipmentFormView-D5g7s2vo.js             2.80 kB │ gzip:  1.38 kB
L56: 
L57: 
L58: dist/assets/AdminReservationsView-DGPCk1l-.js         2.86 kB │ gzip:  1.39 kB
L59: 
L60: 
L61: dist/assets/RegisterView-CEcwgXqY.js                  3.16 kB │ gzip:  1.66 kB
L62: 
L63: 
L64: dist/assets/AdminReservationManageView-t4zsqZc3.js    3.66 kB │ gzip:  1.80 kB
L65: 
L66: 
L67: dist/assets/UserManagementView-BScLhutC.js            4.30 kB │ gzip:  1.92 kB
L68: 
L69: 
L70: dist/assets/ProfileView-BFtPRKDB.js                   4.32 kB │ gzip:  1.97 kB
L71: 
L72: 
L73: dist/assets/useReservationReview-DnX-51Vy.js          4.70 kB │ gzip:  1.90 kB
L74: 
L75: 
L76: dist/assets/UsageRegistrationView-C3jgj-Wz.js         4.77 kB │ gzip:  2.32 kB
L77: 
L78: 
L79: dist/assets/EquipmentDetailView-bsXUYUn2.js           4.90 kB │ gzip:  2.32 kB
L80: 
L81: 
L82: dist/assets/MyReservationsView-CD5yg5xZ.js            6.03 kB │ gzip:  2.51 kB
L83: 
L84: 
L85: dist/assets/index-DsCW87Lb.js                       172.94 kB │ gzip: 65.62 kB
L86: 
L87: 
L88: ✓ built in 9.26s
L89: 
L90: 
````


<a id="us10-frontend-d-final"></a>

## evidence/us10/frontend-d-final.txt

- 原SHA-256：`965ee362b255494a54ed6f9040f30210682df89a325787c22b55fd1cd8d30274`
- 原大小：1881字节；共81行。
- 本页保留：81行（全部输出）。

````text
L1: (node:1012) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L2: 
L3: 
L4: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L5: 
L6: 
L7: (Use `node --trace-warnings ...` to show where the warning was created)
L8: 
L9: 
L10: (node:1012) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L11: 
L12: 
L13: (node:1012) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L14: 
L15: 
L16: (node:1012) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L17: 
L18: 
L19: ✔ past approved reservations remain accessible, pending excluded (110.2666ms)
L20: 
L21: 
L22: ✔ refresh restores server in-use record (68.3165ms)
L23: 
L24: 
L25: ✔ completed record restores original notes and no write control (79.625ms)
L26: 
L27: 
L28: ✔ failed query never appears unstarted and retry recovers (150.5393ms)
L29: 
L30: 
L31: ✔ lost start response recovers in-use from server (156.3745ms)
L32: 
L33: 
L34: ✔ lost finish response recovers completed and first notes (231.9359ms)
L35: 
L36: 
L37: ✔ failed write followed by failed recovery leaves unknown state (140.3544ms)
L38: 
L39: 
L40: ✔ duplicate clicks submit once and disable selector (248.124ms)
L41: 
L42: 
L43: ✔ 1000 supplementary codepoints allowed, 1001 blocked (336.6933ms)
L44: 
L45: 
L46: ✔ empty notes are submitted as empty string (139.829ms)
L47: 
L48: 
L49: ✔ selection is written to URL and reads status (154.4328ms)
L50: 
L51: 
L52: ✔ API preserves explicit null but rejects missing data or business failure (1.6465ms)
L53: 
L54: 
L55: ✔ route navigation during write cannot apply previous reservation response (340.1528ms)
L56: 
L57: 
L58: ℹ tests 13
L59: 
L60: 
L61: ℹ suites 0
L62: 
L63: 
L64: ℹ pass 13
L65: 
L66: 
L67: ℹ fail 0
L68: 
L69: 
L70: ℹ cancelled 0
L71: 
L72: 
L73: ℹ skipped 0
L74: 
L75: 
L76: ℹ todo 0
L77: 
L78: 
L79: ℹ duration_ms 3578.8989
L80: 
L81: 
````


<a id="us10-frontend-d-first"></a>

## evidence/us10/frontend-d-first.txt

- 原SHA-256：`33547a1a6fe98c3ce6aa7168b3a25a021322e8ecb29017bac8a7097c5a818553`
- 原大小：1794字节；共78行。
- 本页保留：78行（全部输出）。

````text
L1: (node:46352) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L2: 
L3: 
L4: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L5: 
L6: 
L7: (Use `node --trace-warnings ...` to show where the warning was created)
L8: 
L9: 
L10: (node:46352) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L11: 
L12: 
L13: (node:46352) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L14: 
L15: 
L16: (node:46352) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L17: 
L18: 
L19: ✔ past approved reservations remain accessible, pending excluded (75.4166ms)
L20: 
L21: 
L22: ✔ refresh restores server in-use record (73.1381ms)
L23: 
L24: 
L25: ✔ completed record restores original notes and no write control (77.0425ms)
L26: 
L27: 
L28: ✔ failed query never appears unstarted and retry recovers (154.0421ms)
L29: 
L30: 
L31: ✔ lost start response recovers in-use from server (153.9034ms)
L32: 
L33: 
L34: ✔ lost finish response recovers completed and first notes (229.7741ms)
L35: 
L36: 
L37: ✔ failed write followed by failed recovery leaves unknown state (154.7994ms)
L38: 
L39: 
L40: ✔ duplicate clicks submit once and disable selector (262.623ms)
L41: 
L42: 
L43: ✔ 1000 supplementary codepoints allowed, 1001 blocked (339.2842ms)
L44: 
L45: 
L46: ✔ empty notes are submitted as empty string (162.5955ms)
L47: 
L48: 
L49: ✔ selection is written to URL and reads status (149.8981ms)
L50: 
L51: 
L52: ✔ API preserves explicit null but rejects missing data or business failure (0.9631ms)
L53: 
L54: 
L55: ℹ tests 12
L56: 
L57: 
L58: ℹ suites 0
L59: 
L60: 
L61: ℹ pass 12
L62: 
L63: 
L64: ℹ fail 0
L65: 
L66: 
L67: ℹ cancelled 0
L68: 
L69: 
L70: ℹ skipped 0
L71: 
L72: 
L73: ℹ todo 0
L74: 
L75: 
L76: ℹ duration_ms 28091.2379
L77: 
L78: 
````


<a id="us10-frontend-regression"></a>

## evidence/us10/frontend-regression.txt

- 原SHA-256：`91612ea338e65a9db633026e1cba03b149f98d250544b6ccfccf5745bce0001c`
- 原大小：10713字节；共453行。
- 本页保留：453行（全部输出）。

````text
L1: 
L2: 
L3: 
L4: > lab-share-auth-frontend@1.0.0 test
L5: 
L6: 
L7: > node --test tests/time.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/equipment-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/reservation-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/admin-reservations-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/admin-reservation-manage-ui.test.mjs && node --experimental-test-module-mocks --loader ./tests/vue-loader.mjs --test tests/usage-ui.test.mjs
L8: 
L9: 
L10: 
L11: 
L12: 
L13: ✔ Shanghai date crosses UTC day independently of host timezone (16.307ms)
L14: 
L15: 
L16: ✔ seven inclusive booking dates cross month and year (2.0056ms)
L17: 
L18: 
L19: ✔ slot labels and UTC times display in Shanghai (0.8463ms)
L20: 
L21: 
L22: ✔ Shanghai slot range includes date and end time (0.4423ms)
L23: 
L24: 
L25: ℹ tests 4
L26: 
L27: 
L28: ℹ suites 0
L29: 
L30: 
L31: ℹ pass 4
L32: 
L33: 
L34: ℹ fail 0
L35: 
L36: 
L37: ℹ cancelled 0
L38: 
L39: 
L40: ℹ skipped 0
L41: 
L42: 
L43: ℹ todo 0
L44: 
L45: 
L46: ℹ duration_ms 165.169
L47: 
L48: 
L49: (node:23408) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L50: 
L51: 
L52: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L53: 
L54: 
L55: (Use `node --trace-warnings ...` to show where the warning was created)
L56: 
L57: 
L58: [Vue Router warn]: No match found for location with path "/equipment"
L59: 
L60: 
L61: [Vue Router warn]: No match found for location with path "/equipment"
L62: 
L63: 
L64: (node:23408) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L65: 
L66: 
L67: (node:23408) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L68: 
L69: 
L70: (node:23408) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L71: 
L72: 
L73: ✔ directory exposes filters and only admins see create (19.2694ms)
L74: 
L75: 
L76: ✔ create form renders bounded editable fields (3.5743ms)
L77: 
L78: 
L79: ✔ six equipment API calls use exact contract paths and payloads (1.1508ms)
L80: 
L81: 
L82: ✔ reservation API uses the US-07 contract path and payload (11.8434ms)
L83: 
L84: 
L85: ✔ purpose unicode count — 200 emojis allowed, 201 rejected (0.3651ms)
L86: 
L87: 
L88: ✔ purpose unicode count — 199 bmp + 1 emoji = 200 codepoints allowed (0.1495ms)
L89: 
L90: 
L91: ✔ purpose unicode count — 200 chinese allowed, 201 rejected (0.1391ms)
L92: 
L93: 
L94: ✔ purpose unicode count — trims whitespace before codepoint check (0.1663ms)
L95: 
L96: 
L97: ✔ purpose unicode count — 超长 purpose blocks POST before it is sent (0.8432ms)
L98: 
L99: 
L100: ✔ availability renders exactly 24 Shanghai slots with accessible state text (68.6168ms)
L101: 
L102: 
L103: ℹ tests 10
L104: 
L105: 
L106: ℹ suites 0
L107: 
L108: 
L109: ℹ pass 10
L110: 
L111: 
L112: ℹ fail 0
L113: 
L114: 
L115: ℹ cancelled 0
L116: 
L117: 
L118: ℹ skipped 0
L119: 
L120: 
L121: ℹ todo 0
L122: 
L123: 
L124: ℹ duration_ms 1324.9641
L125: 
L126: 
L127: (node:22616) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L128: 
L129: 
L130: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L131: 
L132: 
L133: (Use `node --trace-warnings ...` to show where the warning was created)
L134: 
L135: 
L136: (node:22616) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L137: 
L138: 
L139: (node:22616) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L140: 
L141: 
L142: (node:22616) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L143: 
L144: 
L145: ✔ exposes exactly five real reservation statuses and no sixth status (4.4121ms)
L146: 
L147: 
L148: ✔ reuses the documented reservation endpoints without sending a status filter (1.3883ms)
L149: 
L150: 
L151: ✔ loads the reservation list with Shanghai dates, purposes and status labels (123.9052ms)
L152: 
L153: 
L154: ✔ filters by all and by each of the five statuses (618.7667ms)
L155: 
L156: 
L157: ✔ shows empty states for no reservations and for an empty filter result (235.6531ms)
L158: 
L159: 
L160: ✔ opens a reservation detail with full Shanghai time, purpose and status (152.4154ms)
L161: 
L162: 
L163: ✔ shows cancel only for future PENDING and APPROVED reservations (76.3671ms)
L164: 
L165: 
L166: ✔ hides cancel from administrators but keeps details (76.6935ms)
L167: 
L168: 
L169: ✔ asks for confirmation with equipment, time and purpose before posting (264.9862ms)
L170: 
L171: 
L172: ✔ cancels only after confirmation and reloads the list (201.1424ms)
L173: 
L174: 
L175: ✔ reloads the open detail after a successful cancellation (296.1577ms)
L176: 
L177: 
L178: ✔ refetches server state after a 409 conflict (215.1297ms)
L179: 
L180: 
L181: ✔ handles 403, 404 and network errors without dropping existing rows (670.0087ms)
L182: 
L183: 
L184: ✔ prevents duplicate cancellation submissions (322.9379ms)
L185: 
L186: 
L187: ✔ shows the rejection reason in detail only for rejected reservations (281.058ms)
L188: 
L189: 
L190: ℹ tests 15
L191: 
L192: 
L193: ℹ suites 0
L194: 
L195: 
L196: ℹ pass 15
L197: 
L198: 
L199: ℹ fail 0
L200: 
L201: 
L202: ℹ cancelled 0
L203: 
L204: 
L205: ℹ skipped 0
L206: 
L207: 
L208: ℹ todo 0
L209: 
L210: 
L211: ℹ duration_ms 5721.0542
L212: 
L213: 
L214: (node:29880) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L215: 
L216: 
L217: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L218: 
L219: 
L220: (Use `node --trace-warnings ...` to show where the warning was created)
L221: 
L222: 
L223: (node:29880) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L224: 
L225: 
L226: (node:29880) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L227: 
L228: 
L229: (node:29880) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L230: 
L231: 
L232: ✔ exposes pending list and review endpoints with the documented methods (5.7093ms)
L233: 
L234: 
L235: ✔ loads the pending list with equipment, applicant, time and purpose (135.1529ms)
L236: 
L237: 
L238: ✔ shows an empty state when there are no pending reservations (84.1208ms)
L239: 
L240: 
L241: ✔ asks for approval confirmation before sending the request (200.637ms)
L242: 
L243: 
L244: ✔ approves after confirmation and reloads the pending list (249.079ms)
L245: 
L246: 
L247: ✔ validates the reject reason with Unicode code point boundaries (433.5439ms)
L248: 
L249: 
L250: ✔ rejects with a valid reason and reloads the pending list (343.363ms)
L251: 
L252: 
L253: ✔ refetches the pending list after a 409 conflict (247.2074ms)
L254: 
L255: 
L256: ✔ handles 403, 404 and network errors without losing existing rows (714.8137ms)
L257: 
L258: 
L259: ✔ prevents duplicate review submissions while a request is in flight (323.4498ms)
L260: 
L261: 
L262: ℹ tests 10
L263: 
L264: 
L265: ℹ suites 0
L266: 
L267: 
L268: ℹ pass 10
L269: 
L270: 
L271: ℹ fail 0
L272: 
L273: 
L274: ℹ cancelled 0
L275: 
L276: 
L277: ℹ skipped 0
L278: 
L279: 
L280: ℹ todo 0
L281: 
L282: 
L283: ℹ duration_ms 4606.7686
L284: 
L285: 
L286: (node:12220) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L287: 
L288: 
L289: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L290: 
L291: 
L292: (Use `node --trace-warnings ...` to show where the warning was created)
L293: 
L294: 
L295: (node:12220) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L296: 
L297: 
L298: (node:12220) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L299: 
L300: 
L301: (node:12220) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L302: 
L303: 
L304: ✔ loads all reservations by default with equipment, applicant, time and status (107.9963ms)
L305: 
L306: 
L307: ✔ filters by each of the five statuses through the documented query parameter (436.8808ms)
L308: 
L309: 
L310: ✔ shows approval actions only for pending reservations (93.5587ms)
L311: 
L312: 
L313: ✔ shows the rejection reason only for rejected reservations (76.8934ms)
L314: 
L315: 
L316: ✔ asks for approval confirmation before sending the request (264.8982ms)
L317: 
L318: 
L319: ✔ approves after confirmation and reloads the list (245.7798ms)
L320: 
L321: 
L322: ✔ validates the reject reason and reloads after a successful rejection (591.0888ms)
L323: 
L324: 
L325: [Vue Router warn]: No match found for location with path "/profile"
L326: 
L327: 
L328: [Vue Router warn]: No match found for location with path "/equipment"
L329: 
L330: 
L331: [Vue Router warn]: No match found for location with path "/usage"
L332: 
L333: 
L334: ✔ refetches after 409 and reports 403, 404 and network errors (958.4804ms)
L335: 
L336: 
L337: [Vue Router warn]: No match found for location with path "/profile"
L338: 
L339: 
L340: [Vue Router warn]: No match found for location with path "/system/user"
L341: 
L342: 
L343: [Vue Router warn]: No match found for location with path "/equipment"
L344: 
L345: 
L346: ✔ shows the management entry only to administrators (203.0387ms)
L347: 
L348: 
L349: ✔ prevents duplicate review submissions while a request is in flight (291.9481ms)
L350: 
L351: 
L352: ℹ tests 10
L353: 
L354: 
L355: ℹ suites 0
L356: 
L357: 
L358: ℹ pass 10
L359: 
L360: 
L361: ℹ fail 0
L362: 
L363: 
L364: ℹ cancelled 0
L365: 
L366: 
L367: ℹ skipped 0
L368: 
L369: 
L370: ℹ todo 0
L371: 
L372: 
L373: ℹ duration_ms 5235.5424
L374: 
L375: 
L376: (node:39928) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L377: 
L378: 
L379: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L380: 
L381: 
L382: (Use `node --trace-warnings ...` to show where the warning was created)
L383: 
L384: 
L385: (node:39928) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L386: 
L387: 
L388: (node:39928) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L389: 
L390: 
L391: (node:39928) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L392: 
L393: 
L394: ✔ past approved reservations remain accessible, pending excluded (86.2416ms)
L395: 
L396: 
L397: ✔ refresh restores server in-use record (15.473ms)
L398: 
L399: 
L400: ✔ completed record restores original notes and no write control (72.4335ms)
L401: 
L402: 
L403: ✔ failed query never appears unstarted and retry recovers (151.5167ms)
L404: 
L405: 
L406: ✔ lost start response recovers in-use from server (169.8551ms)
L407: 
L408: 
L409: ✔ lost finish response recovers completed and first notes (253.0309ms)
L410: 
L411: 
L412: ✔ failed write followed by failed recovery leaves unknown state (180.9711ms)
L413: 
L414: 
L415: ✔ duplicate clicks submit once and disable selector (247.6271ms)
L416: 
L417: 
L418: ✔ 1000 supplementary codepoints allowed, 1001 blocked (342.2571ms)
L419: 
L420: 
L421: ✔ empty notes are submitted as empty string (154.3581ms)
L422: 
L423: 
L424: ✔ selection is written to URL and reads status (154.3039ms)
L425: 
L426: 
L427: ✔ API preserves explicit null but rejects missing data or business failure (1.2606ms)
L428: 
L429: 
L430: ℹ tests 12
L431: 
L432: 
L433: ℹ suites 0
L434: 
L435: 
L436: ℹ pass 12
L437: 
L438: 
L439: ℹ fail 0
L440: 
L441: 
L442: ℹ cancelled 0
L443: 
L444: 
L445: ℹ skipped 0
L446: 
L447: 
L448: ℹ todo 0
L449: 
L450: 
L451: ℹ duration_ms 3389.537
L452: 
L453: 
````


<a id="us10-isolated-vite-config"></a>

## evidence/us10/isolated-vite-config.txt

- 原SHA-256：`edbd4adaec2ab72d93a0d573525251f08a49229effc9fb36aa400c6fee01e6a0`
- 原大小：158字节；共2行。
- 本页保留：2行（全部输出）。

````text
L1: PASS: missing port rejected; backend8080 rejected; frontend5173 rejected; same port rejected; explicit localhost proxy and strict port verified (5 checks).
L2: 
````


<a id="us10-mysql-default-disabled"></a>

## evidence/us10/mysql-default-disabled.txt

- 原SHA-256：`88a8bbe0774b6aa823507e2808591f552174f3a97dd9ad73ebcaecb25d29a8e3`
- 原大小：1953字节；共78行。
- 本页保留：78行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: [INFO] 
L4: 
L5: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L6: 
L7: [INFO] Building lab-share-auth 1.0.0
L8: 
L9: [INFO]   from pom.xml
L10: 
L11: [INFO] --------------------------------[ jar ]---------------------------------
L12: 
L13: [INFO] 
L14: 
L15: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L16: 
L17: [INFO] Copying 1 resource from src\main\resources to target\classes
L18: 
L19: [INFO] Copying 3 resources from src\main\resources to target\classes
L20: 
L21: [INFO] 
L22: 
L23: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L24: 
L25: [INFO] Nothing to compile - all classes are up to date.
L26: 
L27: [INFO] 
L28: 
L29: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L30: 
L31: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L32: 
L33: [INFO] 
L34: 
L35: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L36: 
L37: [INFO] Nothing to compile - all classes are up to date.
L38: 
L39: [INFO] 
L40: 
L41: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L42: 
L43: [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
L44: 
L45: [INFO] 
L46: 
L47: [INFO] -------------------------------------------------------
L48: 
L49: [INFO]  T E S T S
L50: 
L51: [INFO] -------------------------------------------------------
L52: 
L53: [INFO] Running com.lab.share.auth.usage.UsageMySqlTest
L54: 
L55: [WARNING] Tests run: 7, Failures: 0, Errors: 0, Skipped: 7, Time elapsed: 0.003 s -- in com.lab.share.auth.usage.UsageMySqlTest
L56: 
L57: [INFO] 
L58: 
L59: [INFO] Results:
L60: 
L61: [INFO] 
L62: 
L63: [WARNING] Tests run: 7, Failures: 0, Errors: 0, Skipped: 7
L64: 
L65: [INFO] 
L66: 
L67: [INFO] ------------------------------------------------------------------------
L68: 
L69: [INFO] BUILD SUCCESS
L70: 
L71: [INFO] ------------------------------------------------------------------------
L72: 
L73: [INFO] Total time:  2.567 s
L74: 
L75: [INFO] Finished at: 2026-11-25T15:07:47+08:00
L76: 
L77: [INFO] ------------------------------------------------------------------------
L78: 
````


<a id="us10-mysql-initialize"></a>

## evidence/us10/mysql-initialize.txt

- 原SHA-256：`5386a88de3665e068694652c55e2882910c03704561043793a6d14ad3abe31a5`
- 原大小：1318字节；共32行。
- 本页保留：32行（全部输出）。

````text
L1: mysqld.exe : 2026-11-25T07:03:10.943171Z 0 [System] [MY-015017] [Server] MySQL Server Initialization - start.
L2: 
L3: 所在位置 行:12 字符: 1
L4: 
L5: + & (Join-Path $mysqlRoot 'bin\mysqld.exe') --no-defaults --initialize- ...
L6: 
L7: + ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
L8: 
L9:     + CategoryInfo          : NotSpecified: (2026-11-25T07:0...zation - start.:String) [], RemoteException
L10: 
L11:     + FullyQualifiedErrorId : NativeCommandError
L12: 
L13:  
L14: 
L15: 2026-11-25T07:03:10.980532Z 0 [System] [MY-013169] [Server] C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-
L16: 
L17: desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\mysql\mysql-8.4.13-winx64\bin\mysqld.exe (mysqld 8.4.13) initializin
L18: 
L19: g of server in progress as process 45464
L20: 
L21: 2026-11-25T07:03:10.980887Z 0 [System] [MY-015150] [Server] Server version with update: '8.4.13.0'
L22: 
L23: 2026-11-25T07:03:11.049191Z 1 [System] [MY-013576] [InnoDB] InnoDB initialization has started.
L24: 
L25: 2026-11-25T07:03:11.361638Z 1 [System] [MY-013577] [InnoDB] InnoDB initialization has ended.
L26: 
L27: 2026-11-25T07:03:12.522286Z 5 [Warning] [MY-010453] [Server] root@localhost is created with an empty password ! Please 
L28: 
L29: consider switching off the --initialize-insecure option.
L30: 
L31: 2026-11-25T07:03:13.847586Z 0 [System] [MY-015018] [Server] MySQL Server Initialization - end.
L32: 
````


<a id="us10-mysql-server"></a>

## evidence/us10/mysql-server.txt

- 原SHA-256：`c9a709dff529fc2209a0391b17cf1c5c3ca7104f36cb2c655f7bed6f452a6ec0`
- 原大小：1940字节；共24行。
- 本页保留：24行（全部输出）。

````text
L1: 2026-11-25T07:03:43.084567Z 0 [System] [MY-015015] [Server] MySQL Server - start.
L2: 
L3: 2026-11-25T07:03:43.273655Z 0 [System] [MY-010116] [Server] C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\mysql\mysql-8.4.13-winx64\bin\mysqld.exe (mysqld 8.4.13) starting as process 45792
L4: 
L5: 2026-11-25T07:03:43.273664Z 0 [System] [MY-015150] [Server] Server version with update: '8.4.13.0'
L6: 
L7: 2026-11-25T07:03:43.292556Z 1 [System] [MY-013576] [InnoDB] InnoDB initialization has started.
L8: 
L9: 2026-11-25T07:03:43.660454Z 1 [System] [MY-013577] [InnoDB] InnoDB initialization has ended.
L10: 
L11: 2026-11-25T07:03:43.980768Z 0 [Warning] [MY-010068] [Server] CA certificate ca.pem is self signed.
L12: 
L13: 2026-11-25T07:03:43.981928Z 0 [System] [MY-013602] [Server] Channel mysql_main configured to support TLS. Encrypted connections are now supported for this channel.
L14: 
L15: 2026-11-25T07:03:44.070561Z 0 [System] [MY-010931] [Server] C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\mysql\mysql-8.4.13-winx64\bin\mysqld.exe: ready for connections. Version: '8.4.13'  socket: ''  port: 61381  MySQL Community Server - GPL.
L16: 
L17: 2026-11-25T07:07:03.016223Z 137 [System] [MY-013172] [Server] Received SHUTDOWN from user root. Shutting down mysqld (Version: 8.4.13).
L18: 
L19: 2026-11-25T07:07:03.016739Z 0 [System] [MY-013105] [Server] C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\mysql\mysql-8.4.13-winx64\bin\mysqld.exe: Normal shutdown.
L20: 
L21: 2026-11-25T07:07:03.788276Z 0 [System] [MY-010910] [Server] C:\Users\xsy\Documents\Codex\2026-11-03\github-c-users-xsy-desktop-bmad\outputs\BMAD-Lab-Booking\.local\tools\mysql\mysql-8.4.13-winx64\bin\mysqld.exe: Shutdown complete (mysqld 8.4.13)  MySQL Community Server - GPL.
L22: 
L23: 2026-11-25T07:07:03.788666Z 0 [System] [MY-015016] [Server] MySQL Server - end.
L24: 
````


<a id="us10-mysql-shutdown"></a>

## evidence/us10/mysql-shutdown.txt

- 原SHA-256：`fc823293508f06043eeb67caaedd700a6c296031d941ce869792804970786228`
- 原大小：194字节；共2行。
- 本页保留：2行（全部输出）。

````text
L1: Verified own PID/datadir before mysqladmin shutdown. PID 10420 stopped. Data retained at D:\BMAD-Team-Project\.idea\local-runtime\us10_mysql_20261125_150310. No pre-existing instance stopped.
L2: 
````


<a id="us10-review-fix-backend"></a>

## evidence/us10/review-fix-backend.txt

- 原SHA-256：`3255e5f33de99d26ee29077034f1cd26a555ac074b432412399ecc2c79819282`
- 原大小：427795字节；共6092行。
- 本页保留：7行（结果及时间节选）。

````text
L87: 2026-11-25T15:21:11.324+08:00  INFO 24776 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Starting UsageIntegrationTest using Java 17.0.21 with PID 24776 (started by xsy in D:\BMAD-Team-Project\backend)
L2561: 2026-11-25T15:21:20.815+08:00  INFO 24776 --- [           main] c.l.s.auth.usage.UsageIntegrationTest    : Started UsageIntegrationTest in 9.775 seconds (process running for 10.906)
L6069: [INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 12.00 s -- in com.lab.share.auth.usage.UsageIntegrationTest
L6077: [INFO] Tests run: 34, Failures: 0, Errors: 0, Skipped: 0
L6083: [INFO] BUILD SUCCESS
L6087: [INFO] Total time:  21.323 s
L6089: [INFO] Finished at: 2026-11-25T15:21:23+08:00
````


<a id="us10-review-fix-frontend-final"></a>

## evidence/us10/review-fix-frontend-final.txt

- 原SHA-256：`e833ac2e825e0fb87a0010c06d13b845a3e93c45938669cf4cb70214219aae7d`
- 原大小：2361字节；共68行。
- 本页保留：68行（全部输出）。

````text
L1: (node:24904) ExperimentalWarning: `--experimental-loader` may be removed in the future; instead use `register()`:
L2: 
L3: --import 'data:text/javascript,import { register } from "node:module"; import { pathToFileURL } from "node:url"; register("./tests/vue-loader.mjs", pathToFileURL("./")); register("./tests/vue-loader.mjs", pathToFileURL("./"));'
L4: 
L5: (Use `node --trace-warnings ...` to show where the warning was created)
L6: 
L7: (node:24904) ExperimentalWarning: Module mocking is an experimental feature and might change at any time
L8: 
L9: (node:24904) DeprecationWarning: mock.module(): options.defaultExport is deprecated. Use options.exports.default instead.
L10: 
L11: (node:24904) DeprecationWarning: mock.module(): options.namedExports is deprecated. Use options.exports instead.
L12: 
L13: ✔ past approved reservations remain accessible, pending excluded (106.3991ms)
L14: 
L15: ✔ refresh restores server in-use record (71.5305ms)
L16: 
L17: ✔ completed record restores original notes and no write control (79.0243ms)
L18: 
L19: ✔ failed query never appears unstarted and retry recovers (170.4573ms)
L20: 
L21: ✔ lost start response recovers in-use from server (173.4008ms)
L22: 
L23: ✔ lost finish response recovers completed and first notes (246.9256ms)
L24: 
L25: ✔ failed write followed by failed recovery leaves unknown state (141.3358ms)
L26: 
L27: ✔ duplicate clicks submit once and disable selector (247.3467ms)
L28: 
L29: ✔ 1000 supplementary codepoints allowed, 1001 blocked (345.058ms)
L30: 
L31: ✔ empty notes are submitted as empty string (156.7663ms)
L32: 
L33: ✔ selection is written to URL and reads status (168.8291ms)
L34: 
L35: ✔ API preserves explicit null but rejects missing data or business failure (0.8235ms)
L36: 
L37: ✔ route navigation during write cannot apply previous reservation response (315.1115ms)
L38: 
L39: ✔ lookup and start use reservation ID while finish uses usage ID (228.4823ms)
L40: 
L41: ✔ delayed router replacement immediately hides previous actionable usage (247.2491ms)
L42: 
L43: ✔ late A GET success cannot overwrite B (345.9347ms)
L44: 
L45: ✔ late A GET failure cannot overwrite B (307.6319ms)
L46: 
L47: ✔ A-B-A write recovery invalidates older GET success (465.9123ms)
L48: 
L49: ✔ A-B-A write recovery invalidates older GET failure (512.3874ms)
L50: 
L51: ✔ empty approved list and server start rules are explained (83.2124ms)
L52: 
L53: ℹ tests 20
L54: 
L55: ℹ suites 0
L56: 
L57: ℹ pass 20
L58: 
L59: ℹ fail 0
L60: 
L61: ℹ cancelled 0
L62: 
L63: ℹ skipped 0
L64: 
L65: ℹ todo 0
L66: 
L67: ℹ duration_ms 6236.3758
L68: 
````


<a id="us10-review-fix-mysql-shutdown"></a>

## evidence/us10/review-fix-mysql-shutdown.txt

- 原SHA-256：`51867637105ec6a50cbbdcd9cc91badc426f14d65503405c5fb9ed0cd3cdb98b`
- 原大小：185字节；共2行。
- 本页保留：2行（全部输出）。

````text
L1: Only review PID 13076 stopped after datadir verification; retained D:\BMAD-Team-Project\.idea\local-runtime\us10_mysql_20261125_150310, database us10_isolated_review_20261125_152617.
L2: 
````


<a id="us10-review-fix-mysql"></a>

## evidence/us10/review-fix-mysql.txt

- 原SHA-256：`56069c3348e9ee5820cad185c617c3ec71d549315d0aa560f0217eb4c0472eb7`
- 原大小：4614字节；共108行。
- 本页保留：108行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: [INFO] 
L4: 
L5: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L6: 
L7: [INFO] Building lab-share-auth 1.0.0
L8: 
L9: [INFO]   from pom.xml
L10: 
L11: [INFO] --------------------------------[ jar ]---------------------------------
L12: 
L13: [INFO] 
L14: 
L15: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L16: 
L17: [INFO] Copying 1 resource from src\main\resources to target\classes
L18: 
L19: [INFO] Copying 3 resources from src\main\resources to target\classes
L20: 
L21: [INFO] 
L22: 
L23: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L24: 
L25: [INFO] Nothing to compile - all classes are up to date.
L26: 
L27: [INFO] 
L28: 
L29: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L30: 
L31: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L32: 
L33: [INFO] 
L34: 
L35: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L36: 
L37: [INFO] Nothing to compile - all classes are up to date.
L38: 
L39: [INFO] 
L40: 
L41: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L42: 
L43: [INFO] Using auto detected provider org.apache.maven.surefire.junitplatform.JUnitPlatformProvider
L44: 
L45: [INFO] 
L46: 
L47: [INFO] -------------------------------------------------------
L48: 
L49: [INFO]  T E S T S
L50: 
L51: [INFO] -------------------------------------------------------
L52: 
L53: [INFO] Running com.lab.share.auth.usage.UsageMySqlTest
L54: 
L55: 15:26:48.035 [main] INFO org.flywaydb.core.FlywayExecutor -- Database: jdbc:mysql://127.0.0.1:61568/us10_isolated_review_20261125_152617 (MySQL 8.4)
L56: 
L57: 15:26:48.051 [main] WARN org.flywaydb.core.internal.database.base.Database -- Flyway upgrade recommended: MySQL 8.4 is newer than this version of Flyway and support has not been tested. The latest supported version of MySQL is 8.1.
L58: 
L59: 15:26:48.076 [main] INFO org.flywaydb.core.internal.schemahistory.JdbcTableSchemaHistory -- Schema history table `us10_isolated_review_20261125_152617`.`flyway_schema_history` does not exist yet
L60: 
L61: 15:26:48.080 [main] INFO org.flywaydb.core.internal.command.DbValidate -- Successfully validated 3 migrations (execution time 00:00.019s)
L62: 
L63: 15:26:48.108 [main] INFO org.flywaydb.core.internal.schemahistory.JdbcTableSchemaHistory -- Creating Schema History table `us10_isolated_review_20261125_152617`.`flyway_schema_history` ...
L64: 
L65: 15:26:48.168 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Current version of schema `us10_isolated_review_20261125_152617`: << Empty Schema >>
L66: 
L67: 15:26:48.180 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Migrating schema `us10_isolated_review_20261125_152617` to version "1 - accounts and sessions"
L68: 
L69: 15:26:48.283 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Migrating schema `us10_isolated_review_20261125_152617` to version "2 - equipment and reservation occupation"
L70: 
L71: 15:26:48.364 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Successfully applied 2 migrations to schema `us10_isolated_review_20261125_152617`, now at version v2 (execution time 00:00.137s)
L72: 
L73: 15:26:48.410 [main] INFO org.flywaydb.core.FlywayExecutor -- Database: jdbc:mysql://127.0.0.1:61568/us10_isolated_review_20261125_152617 (MySQL 8.4)
L74: 
L75: 15:26:48.413 [main] WARN org.flywaydb.core.internal.database.base.Database -- Flyway upgrade recommended: MySQL 8.4 is newer than this version of Flyway and support has not been tested. The latest supported version of MySQL is 8.1.
L76: 
L77: 15:26:48.419 [main] INFO org.flywaydb.core.internal.command.DbValidate -- Successfully validated 3 migrations (execution time 00:00.005s)
L78: 
L79: 15:26:48.426 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Current version of schema `us10_isolated_review_20261125_152617`: 2
L80: 
L81: 15:26:48.431 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Migrating schema `us10_isolated_review_20261125_152617` to version "3 - usage records"
L82: 
L83: 15:26:48.476 [main] INFO org.flywaydb.core.internal.command.DbMigrate -- Successfully applied 1 migration to schema `us10_isolated_review_20261125_152617`, now at version v3 (execution time 00:00.034s)
L84: 
L85: [INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.486 s -- in com.lab.share.auth.usage.UsageMySqlTest
L86: 
L87: [INFO] 
L88: 
L89: [INFO] Results:
L90: 
L91: [INFO] 
L92: 
L93: [INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
L94: 
L95: [INFO] 
L96: 
L97: [INFO] ------------------------------------------------------------------------
L98: 
L99: [INFO] BUILD SUCCESS
L100: 
L101: [INFO] ------------------------------------------------------------------------
L102: 
L103: [INFO] Total time:  4.555 s
L104: 
L105: [INFO] Finished at: 2026-11-25T15:26:48+08:00
L106: 
L107: [INFO] ------------------------------------------------------------------------
L108: 
````


<a id="experiment-a-y-tests-organizer-backend-package"></a>

## evidence/experiment-a/y/tests/organizer-backend-package.txt

- 原SHA-256：`8e6f20c5969a6143ded38c3054c9f1c09ad4772b2270a55c75a54a451d6ac7bf`
- 原大小：2829字节；共78行。
- 本页保留：78行（全部输出）。

````text
L1: [INFO] Scanning for projects...
L2: 
L3: [INFO] 
L4: 
L5: [INFO] -----------------------< com.lab:lab-share-auth >-----------------------
L6: 
L7: [INFO] Building lab-share-auth 1.0.0
L8: 
L9: [INFO]   from pom.xml
L10: 
L11: [INFO] --------------------------------[ jar ]---------------------------------
L12: 
L13: [INFO] 
L14: 
L15: [INFO] --- resources:3.3.1:resources (default-resources) @ lab-share-auth ---
L16: 
L17: [INFO] Copying 1 resource from src\main\resources to target\classes
L18: 
L19: [INFO] Copying 3 resources from src\main\resources to target\classes
L20: 
L21: [INFO] 
L22: 
L23: [INFO] --- compiler:3.13.0:compile (default-compile) @ lab-share-auth ---
L24: 
L25: [INFO] Recompiling the module because of changed source code.
L26: 
L27: [INFO] Compiling 38 source files with javac [debug parameters release 17] to target\classes
L28: 
L29: [INFO] /D:/BMAD-Team-Project/experimentA/organizer/Y-browser-acceptance-20261130/workspace/backend/src/main/java/com/lab/share/auth/reservation/ReservationService.java: ĳЩ�����ļ�ʹ�û򸲸����ѹ�ʱ�� API��
L30: 
L31: [INFO] /D:/BMAD-Team-Project/experimentA/organizer/Y-browser-acceptance-20261130/workspace/backend/src/main/java/com/lab/share/auth/reservation/ReservationService.java: �й���ϸ��Ϣ, ��ʹ�� -Xlint:deprecation ���±��롣
L32: 
L33: [INFO] 
L34: 
L35: [INFO] --- resources:3.3.1:testResources (default-testResources) @ lab-share-auth ---
L36: 
L37: [INFO] Copying 1 resource from src\test\resources to target\test-classes
L38: 
L39: [INFO] 
L40: 
L41: [INFO] --- compiler:3.13.0:testCompile (default-testCompile) @ lab-share-auth ---
L42: 
L43: [INFO] Recompiling the module because of changed dependency.
L44: 
L45: [INFO] Compiling 8 source files with javac [debug parameters release 17] to target\test-classes
L46: 
L47: [INFO] 
L48: 
L49: [INFO] --- surefire:3.2.5:test (default-test) @ lab-share-auth ---
L50: 
L51: [INFO] Tests are skipped.
L52: 
L53: [INFO] 
L54: 
L55: [INFO] --- jar:3.4.2:jar (default-jar) @ lab-share-auth ---
L56: 
L57: [INFO] Building jar: D:\BMAD-Team-Project\experimentA\organizer\Y-browser-acceptance-20261130\workspace\backend\target\lab-share-auth-1.0.0.jar
L58: 
L59: [INFO] 
L60: 
L61: [INFO] --- spring-boot:3.3.5:repackage (repackage) @ lab-share-auth ---
L62: 
L63: [INFO] Replacing main artifact D:\BMAD-Team-Project\experimentA\organizer\Y-browser-acceptance-20261130\workspace\backend\target\lab-share-auth-1.0.0.jar with repackaged archive, adding nested dependencies in BOOT-INF/.
L64: 
L65: [INFO] The original artifact has been renamed to D:\BMAD-Team-Project\experimentA\organizer\Y-browser-acceptance-20261130\workspace\backend\target\lab-share-auth-1.0.0.jar.original
L66: 
L67: [INFO] ------------------------------------------------------------------------
L68: 
L69: [INFO] BUILD SUCCESS
L70: 
L71: [INFO] ------------------------------------------------------------------------
L72: 
L73: [INFO] Total time:  7.985 s
L74: 
L75: [INFO] Finished at: 2026-11-30T12:53:50+08:00
L76: 
L77: [INFO] ------------------------------------------------------------------------
L78: 
````

