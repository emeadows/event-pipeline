package services

import domain.{CustomerId, DailyMetrics, Money, Transaction, TransactionId}
import java.time.{Instant, LocalDate}
import munit.FunSuite

class AggregatorSpec extends FunSuite:

  /** Build a Transaction for easier test setup. */
  private def tx(
      id: String,
      customer: String,
      amount: Long,
      ts: String
  ): Transaction =
    Transaction(
      id = TransactionId(id),
      customer = CustomerId(customer),
      amount = Money(amount),
      occurredAt = Instant.parse(ts)
    )

  test("aggregate returns empty list for empty input") {
    val result = Aggregator.aggregate(Nil)
    assertEquals(result, Nil)
  }

  test("aggregate sums amounts and counts per day") {
    val t1 = tx(
      "t1",
      "c1",
      100L,
      "2024-10-10T10:00:00Z"
    )
    val t2 = tx(
      "t2",
      "c1",
      250L,
      "2024-10-10T12:00:00Z"
    )

    val result = Aggregator.aggregate(List(t1, t2))

    val expectedDate = LocalDate.of(2024, 10, 10)
    assertEquals(result.size, 1)
    val m = result.head
    assertEquals(m.customer, CustomerId("c1"))
    assertEquals(m.date, expectedDate)
    assertEquals(m.totalAmount, Money(350L))
    assertEquals(m.count, 2L)
  }

  test("aggregate groups by customer and date") {
    val t1 = tx(
      "t1",
      "c1",
      100L,
      "2024-10-10T10:00:00Z"
    )
    val t2 = tx(
      "t2",
      "c1",
      200L,
      "2024-10-11T10:00:00Z"
    )
    val t3 = tx(
      "t3",
      "c2",
      300L,
      "2024-10-10T09:00:00Z"
    )

    val result = Aggregator.aggregate(List(t1, t2, t3))

    val d10 = LocalDate.of(2024, 10, 10)
    val d11 = LocalDate.of(2024, 10, 11)

    val byKey: Map[(CustomerId, LocalDate), DailyMetrics] =
      result.map(m => (m.customer, m.date) -> m).toMap

    assertEquals(result.size, 3)

    val mC1D10 = byKey(CustomerId("c1") -> d10)
    assertEquals(mC1D10.totalAmount, Money(100L))
    assertEquals(mC1D10.count, 1L)

    val mC1D11 = byKey(CustomerId("c1") -> d11)
    assertEquals(mC1D11.totalAmount, Money(200L))
    assertEquals(mC1D11.count, 1L)

    val mC2D10 = byKey(CustomerId("c2") -> d10)
    assertEquals(mC2D10.totalAmount, Money(300L))
    assertEquals(mC2D10.count, 1L)
  }
