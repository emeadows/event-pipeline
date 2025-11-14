package e2e

import app.Main
import cats.effect.{IO, Resource}
import config.{AppConfig, InputConfig, OutputConfig}
import domain.{CustomerId, DailyMetrics, Money}
import fs2.io.file.Path
import io.circe.generic.auto.*
import io.circe.parser.decode
import java.nio.charset.StandardCharsets
import java.nio.file.{Files as JFiles, Path as JPath}
import java.time.LocalDate
import munit.CatsEffectSuite

/** Feature: Aggregate transaction metrics
  *
  * Scenario: Aggregate two rows for the same customer and day Scenario: Skip invalid rows and keep
  * valid ones
  */
class EndToEndSpec extends CatsEffectSuite:

  /** Test world with config and paths. */
  private final case class World(
      config: AppConfig,
      outputPath: Path,
      tempDir: JPath
  )

  /** Wrap an IO step labelled as Given. */
  private def Given[A](
      description: String
  )(io: IO[A]): IO[A] =
    io

  /** Wrap an IO step labelled as When. */
  private def When[A](
      description: String
  )(io: IO[A]): IO[A] =
    io

  /** Wrap an assertion step labelled as Then. */
  private def Then(
      description: String
  )(assertion: => Unit): IO[Unit] =
    IO(assertion)

  /** Create a temp env from CSV input. */
  private def givenCsvEnvironment(
      csv: String
  ): Resource[IO, World] =
    Resource.make {
      IO.blocking {
        val dir = JFiles.createTempDirectory("e2e-spec")
        val in = dir.resolve("input.csv")
        val out = dir.resolve("output.jsonl")

        JFiles.write(
          in,
          csv.getBytes(StandardCharsets.UTF_8)
        )

        val cfg = AppConfig(
          input = InputConfig(in.toString),
          output = OutputConfig(out.toString)
        )

        World(
          cfg,
          Path.fromNioPath(out),
          dir
        )
      }
    } { world =>
      IO.blocking {
        JFiles
          .walk(world.tempDir)
          .sorted(
            java.util.Comparator.reverseOrder()
          )
          .forEach(p => JFiles.deleteIfExists(p))
      }.void
    }

  /** Run the main program for this world. */
  private def whenPipelineRuns(
      world: World
  ): IO[Unit] =
    Main.program(world.config)

  /** Load all DailyMetrics from the output file. */
  private def loadMetrics(
      world: World
  ): IO[List[DailyMetrics]] =
    IO.blocking {
      val bytes =
        JFiles.readAllBytes(world.outputPath.toNioPath)
      new String(bytes, StandardCharsets.UTF_8)
    }.map { text =>
      val lines =
        text.linesIterator.toList
          .filter(_.nonEmpty)
      val decoded =
        lines.map(decode[DailyMetrics])
      decoded.collect { case Right(m) => m }
    }

  /** Check there is exactly one metrics row with these values. */
  private def expectSingleRow(
      metrics: List[DailyMetrics],
      expectedCustomer: CustomerId,
      expectedDate: LocalDate,
      expectedAmount: Money,
      expectedCount: Long
  ): Unit =
    assertEquals(
      metrics.size,
      1,
      clues(metrics)
    )
    val m = metrics.head
    assertEquals(m.customer, expectedCustomer)
    assertEquals(m.date, expectedDate)
    assertEquals(m.totalAmount, expectedAmount)
    assertEquals(m.count, expectedCount)

  test(
    "Scenario: aggregate two rows for the " +
      "same customer and day"
  ) {
    val csv =
      """id,customer_id,amount,timestamp
        |t1,c1,10.50,2024-10-10T10:00:00Z
        |t2,c1,5.25,2024-10-10T11:00:00Z
        |""".stripMargin

    givenCsvEnvironment(csv).use { world =>
      for {
        _ <- Given(
          "I have a CSV file with two valid " +
            "transactions for customer c1"
        )(IO.unit)
        _ <- When("the pipeline is triggered") {
          whenPipelineRuns(world)
        }
        metrics <- When(
          "I read the aggregated metrics from " +
            "the output file"
        )(loadMetrics(world))
        _ <- Then(
          "I see one DailyMetrics row with the " +
            "correct totals"
        ) {
          expectSingleRow(
            metrics,
            expectedCustomer = CustomerId("c1"),
            expectedDate = LocalDate.of(2024, 10, 10),
            expectedAmount = Money(1575L),
            expectedCount = 2L
          )
        }
      } yield ()
    }
  }

  test(
    "Scenario: skip invalid rows and keep " +
      "valid ones"
  ) {
    val csv =
      """id,customer_id,amount,timestamp
        |bad-row-with-not-enough-columns
        |t1,c2,20.00,2024-10-11T09:00:00Z
        |""".stripMargin

    givenCsvEnvironment(csv).use { world =>
      for {
        _ <- Given(
          "I have a CSV file with one invalid " +
            "and one valid transaction"
        )(IO.unit)
        _ <- When("the pipeline is triggered") {
          whenPipelineRuns(world)
        }
        metrics <- When(
          "I read the aggregated metrics from " +
            "the output file"
        )(loadMetrics(world))
        _ <- Then(
          "only the valid row contributes to " +
            "the DailyMetrics output"
        ) {
          expectSingleRow(
            metrics,
            expectedCustomer = CustomerId("c2"),
            expectedDate = LocalDate.of(2024, 10, 11),
            expectedAmount = Money(2000L),
            expectedCount = 1L
          )
        }
      } yield ()
    }
  }
