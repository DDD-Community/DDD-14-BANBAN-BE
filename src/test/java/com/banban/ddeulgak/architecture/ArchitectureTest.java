package com.banban.ddeulgak.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * 헥사고날 아키텍처 규칙.
 *
 * <pre>
 * com.banban.ddeulgak
 * ├── common/                 여러 기능이 함께 쓰는 코드
 * └── {기능}/
 *     ├── adapter/
 *     │   ├── in/             요청을 받는 쪽 (컨트롤러)
 *     │   └── out/            외부를 호출하는 쪽 (DB, 외부 API)
 *     └── application/
 *         ├── domain/         도메인 모델
 *         ├── port/in/        유스케이스 인터페이스와 입출력 객체
 *         ├── port/out/       adapter.out이 구현하는 인터페이스
 *         └── service/        port/in 구현
 * </pre>
 */
@AnalyzeClasses(
    packages = "com.banban.ddeulgak",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule domain_depends_only_on_java_and_domain =
      classes()
          .that()
          .resideInAPackage("..application.domain..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage(
              "java..", "lombok..", "..application.domain..", "com.banban.ddeulgak.common.domain..")
          .because("도메인은 프레임워크에 의존하지 않는다. 프레임워크 타입은 어댑터에서 변환한다");

  @ArchTest
  static final ArchRule port_in_does_not_expose_domain =
      noClasses()
          .that()
          .resideInAPackage("..application.port.in..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..application.domain..")
          .because("port/in은 도메인을 노출하지 않는다. 전용 입출력 객체를 정의한다");

  @ArchTest
  static final ArchRule application_does_not_depend_on_adapter =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..adapter..")
          .because("application은 adapter에 의존하지 않는다. 외부가 필요하면 port/out에 인터페이스를 정의한다");

  @ArchTest
  static final ArchRule application_does_not_depend_on_infrastructure =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "jakarta.persistence..",
              "org.hibernate..",
              "org.springframework.data..",
              "com.querydsl..",
              "org.springframework.web..",
              "org.springframework.http..",
              "jakarta.servlet..")
          .because("application은 DB·웹 기술을 직접 쓰지 않는다. port/out을 정의하고 adapter에서 구현한다");

  @ArchTest
  static final ArchRule adapter_does_not_depend_on_service =
      noClasses()
          .that()
          .resideInAPackage("..adapter..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..application.service..")
          .because("adapter는 서비스 구현에 의존하지 않는다. port/in 인터페이스로 호출한다");

  @ArchTest
  static final ArchRule inbound_adapter_does_not_depend_on_domain =
      noClasses()
          .that()
          .resideInAPackage("..adapter.in..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..application.domain..")
          .because("adapter.in은 도메인을 직접 다루지 않는다. port/in의 입출력 객체를 사용한다");

  @ArchTest
  static final ArchRule inbound_adapter_does_not_depend_on_outbound_adapter =
      noClasses()
          .that()
          .resideInAPackage("..adapter.in..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..adapter.out..")
          .because("adapter.in은 adapter.out에 의존하지 않는다. application을 거쳐 호출한다");

  @ArchTest
  static final ArchRule outbound_adapter_does_not_depend_on_inbound_adapter =
      noClasses()
          .that()
          .resideInAPackage("..adapter.out..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..adapter.in..")
          .because("adapter.out은 adapter.in에 의존하지 않는다");

  @ArchTest
  static final ArchRule common_does_not_depend_on_features =
      noClasses()
          .that()
          .resideInAPackage("com.banban.ddeulgak.common..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..application..", "..adapter..")
          .because("common은 기능 패키지에 의존하지 않는다. 특정 기능에 속한 코드는 그 기능 패키지에 둔다");

  @ArchTest
  static final ArchRule feature_classes_reside_in_defined_packages =
      classes()
          .that()
          .resideInAPackage("com.banban.ddeulgak..")
          .and()
          .resideOutsideOfPackages("com.banban.ddeulgak", "com.banban.ddeulgak.common..")
          .should()
          .resideInAnyPackage(
              "..application.domain..",
              "..application.port.in..",
              "..application.port.out..",
              "..application.service..",
              "..adapter.in..",
              "..adapter.out..")
          .because("기능 코드는 정해진 패키지에 둔다. 공통 코드는 common에 둔다");
}
