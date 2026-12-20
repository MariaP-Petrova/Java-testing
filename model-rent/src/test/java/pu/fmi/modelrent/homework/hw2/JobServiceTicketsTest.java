package pu.fmi.modelrent.homework.hw2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.external.BillingService;
import pu.fmi.modelrent.external.NotificationService;
import pu.fmi.modelrent.external.PaymentDeclinedException;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.JobStatus;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;
import pu.fmi.modelrent.service.JobService;
import pu.fmi.modelrent.service.PriceCalculator;

import java.math.BigDecimal;

/**
 * Домашна работа 2: Поддръжката на ModelRent.
 *
 * <p>Всички тестове от домашното се пишат в този клас. Полетата, анотациите, {@code @BeforeEach} и
 * помощните методи ги добавяте вие. Пример за тест към тикет: {@link TicketExampleTest}.
 */


  // ==================== Част 1. Тестът, на който никой не вярва ====================

  // 1а. Пуснете теста completeJobTest. Той се изпълнява 50 пъти, всички опити едновременно.
  //     Обяснете защо е бавен и защо понякога пада:
  //     напишете отговора като коментар над вашия тест от 1б.



  @ExtendWith(MockitoExtension.class)
class JobServiceTicketsTest {

    @Mock
    private BillingService billingService;

    @Mock
    private NotificationService notificationService;

    private JobService jobService;

    @BeforeEach
    void setUp(){
      jobService = new JobService(new ModelRepository(),new PriceCalculator(),notificationService,billingService);

    }
    private Job runningJob(Client client, String modelName, long tokens){
      Job job = jobService.submitJob(client, modelName, tokens);
      jobService.startJob(job.getId());
      return job;
    }

  // 1б. Вашият тест: бърз и винаги с един и същ резултат.
  //     Когато е готов, изтрийте completeJobTest.


  //Теста е бавен, защото използва BillingServie and NotificationService, които
  //чакат с Thread.sleep. В теста отдолу няма този проблем, защото се използват мокове.
  // Теста пада, защото банката отказва на случаем принцип.

    @Test
    void completeJobTest(){
      Client ana = new Client("Anna", Role.STUDENT);
      Job job = runningJob(ana,"maritsa-small-1",10_000);

      jobService.completeJob(job.getId());

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(job.getModel().isBusy()).isFalse();
      assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000);
      assertThat(job.getPrice()).isEqualByComparingTo("0.50");
      verify(billingService).charge(ana, job.getPrice());
      verify(notificationService).send(ana, "Job #1 completed");
      verifyNoMoreInteractions(billingService, notificationService);
    }



  // ==================== Част 2. Пощенската кутия: основателно или не? ====================

  // Тикет #101 - Неоснователно

  @Test
  void declinedCard(){
      Client ana = spy(new Client("Anna", Role.STUDENT));
      Job job = runningJob(ana, "maritsa-small-1", 10_000);
      doThrow(new PaymentDeclinedException("Card declined")). when(billingService).charge(ana,job.getPrice());

      assertThatThrownBy(()->jobService.completeJob(job.getId()))
              .isExactlyInstanceOf(ModelRentException.class)
              .hasMessage("Payment declined");

      assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
      assertThat(job.getModel().isBusy()).isTrue();
      assertThat(ana.getUsedTokensThisMonth()).isZero();
      verify(ana, never()).addUsedTokens(job.getTokens());
      verifyNoInteractions(notificationService);
  }



  // Тикет #102 - Неоснователно

  @Test
  void freeJob(){
      Client maria = new Client("Maria", Role.PHD);
      Job job = runningJob(maria, "maritsa-small-1", 1);
      assertThat(job.getPrice()).isEqualByComparingTo( BigDecimal.ZERO);

      jobService.completeJob(job.getId());

      verify(billingService, never()).charge(any(),any());
      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      verify(notificationService).send(maria, "Job #1 completed");
  }

  // Тикет #103 - Неоснователно

  @Test
  void didNotReceiveAnEmail(){
      Client georgi = new Client("Georgi", Role.PARTNER);
      Job job = runningJob(georgi, "trakia-medium-1", 10_000);
      doThrow(new RuntimeException("SMTP server is down"))
              .when(notificationService)
              .send(georgi,"Job #1 completed");

      assertThatCode(()-> jobService.completeJob(job.getId())).doesNotThrowAnyException();

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(job.getModel().isBusy()).isFalse();
      assertThat(georgi.getUsedTokensThisMonth()).isEqualTo(10_000);
      assertThat(job.getPrice()).isEqualByComparingTo("4.00");
      verify(billingService).charge(georgi, job.getPrice());
      verify(notificationService).send(georgi, "Job #1 completed");
  }

  // Тикет #104 - Основателно
  @Test
  void twoTimeBillingWorry(){
      Client ana = spy(new Client("Anna", Role.STUDENT));
      Job job = runningJob(ana, "maritsa-small-1", 10_000);
      doThrow(new PaymentDeclinedException("Card declined"))
              .doNothing()
              .when(billingService)
              .charge(ana, job.getPrice());

      assertThatThrownBy(() -> jobService.completeJob(job.getId()))
              .isExactlyInstanceOf(ModelRentException.class)
              .hasMessage("Payment declined");

      assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
      assertThat(ana.getUsedTokensThisMonth()).isZero();

      jobService.completeJob(job.getId());

      assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
      assertThat(job.getModel().isBusy()).isFalse();
      assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000);
      verify(billingService, times(2)).charge(ana, job.getPrice());
      verify(ana, times(1)).addUsedTokens(10_000);
      verify(notificationService, times(1)).send(ana, "Job #1 completed");
  }

  // Тикет #105 - Остователно - безплатното трябва да си е безплатно

  @Test
  void fakeFreeJob(){
      Client maria = new Client("Maria", Role.PHD);
      Job job = runningJob(maria, "maritsa-small-1",1);

      jobService.completeJob(job.getId());

      assertThat(job.getPrice()).isEqualByComparingTo(BigDecimal.ZERO);
      assertThat(maria.getUsedTokensThisMonth()).isEqualTo(1);
  }
}
