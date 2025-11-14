package pipeline

import algebra.{MetricsSink, TransactionSource}
import cats.effect.{IO, Ref}
import domain.{CustomerId, DailyMetrics, Money, RawTransaction, TransactionId}
import fs2.Stream
import java.time.{Instant, LocalDate}
import munit.CatsEffectSuite

class PipelineSpec extends CatsEffectSuite:

  /** A simple in-memory transaction source for testing. */
  final class TestSource(lines: List[String]) extends TransactionSource[IO]:

    /** Stream the configured list of lines. */
    override def stream: Stream[IO, String] =
      Stream.emits(lines).covary[IO]

  /** A sink that stores all written metrics in a Ref. */
  final class RecordingSink(ref: Ref[IO, List[DailyMetrics]]) extends MetricsSink[IO]:

    /** Append written metrics to the internal buffer. */
    override def write(
        metrics: List[DailyMetrics]
    ): IO[Unit] =
      ref.update(_ ++ metrics)

  test("parseRow returns a RawTransaction for valid CSV") {
    val line =
      "t1,c1,10.50,2024-10-10T10:00:00Z"

    Pipeline.parseRow(line).map { result =>
      assert(result.nonEmpty, "expected Some(RawTransaction)")
      val raw = result.get
      assertEquals(raw.id, "t1")
      assertEquals(raw.customerId, "c1")
      assertEquals(raw.amount, "10.50")
      assertEquals(
        raw.timestamp,
        "2024-10-10T10:00:00Z"
      )
    }
  }

  test("parseRow returns None for malformed CSV") {
    val line = "only-one-field"

    Pipeline.parseRow(line).map { result =>
      assertEquals(result, None)
    }
  }

  test("validateRow returns Some(Transaction) for valid data") {
    val raw = RawTransaction(
      id = "t1",
      customerId = "c1",
      amount = "12.34",
      timestamp = "2024-10-10T10:00:00Z"
    )

    Pipeline.validateRow(raw).map { result =>
      assert(result.nonEmpty, "expected Some(Transaction)")
      val tx = result.get
      assertEquals(tx.id, TransactionId("t1"))
      assertEquals(tx.customer, CustomerId("c1"))
      assertEquals(tx.amount.value, 1234L)
      assertEquals(
        tx.occurredAt,
        Instant.parse("2024-10-10T10:00:00Z")
      )
    }
  }

  test("validateRow returns None for invalid data") {
    val raw = RawTransaction(
      id = "",
      customerId = "",
      amount = "abc",
      timestamp = "not-a-ts"
    )

    Pipeline.validateRow(raw).map { result =>
      assertEquals(result, None)
    }
  }

  test("stream aggregates valid rows and writes metrics") {
    val header =
      "id,customer_id,amount,timestamp"
    val row1 =
      "t1,c1,10.50,2024-10-10T10:00:00Z"
    val row2 =
      "t2,c1,5.25,2024-10-10T11:00:00Z"
    val blank = ""

    val lines = List(header, row1, row2, blank)
    val date = LocalDate.of(2024, 10, 10)

    for {
      ref <- Ref.of[IO, List[DailyMetrics]](Nil)
      src = new TestSource(lines)
      sink = new RecordingSink(ref)
      _ <- Pipeline.stream(src, sink).compile.drain
      seen <- ref.get
    } yield {
      assertEquals(seen.size, 1)
      val m = seen.head
      assertEquals(m.customer, CustomerId("c1"))
      assertEquals(m.date, date)
      assertEquals(m.count, 2L)
      assertEquals(m.totalAmount.value, 1575L)
    }
  }
