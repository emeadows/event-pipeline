package infra

import cats.effect.{IO, Resource}
import cats.syntax.all.*
import domain.{CustomerId, DailyMetrics, Money}
import fs2.io.file.{Files, Path}
import io.circe.generic.auto.*
import io.circe.parser.decode
import java.nio.charset.StandardCharsets
import java.nio.file.{Files as JFiles}
import java.time.LocalDate
import munit.CatsEffectSuite

class FileMetricsSinkSpec extends CatsEffectSuite:

  /** Create and clean up a temporary file path for tests. */
  private def tempFile: Resource[IO, Path] =
    Resource.make {
      IO.blocking {
        val dir = JFiles.createTempDirectory("metrics-test")
        val file = dir.resolve("metrics.jsonl")
        Path.fromNioPath(file)
      }
    } { path =>
      IO.blocking {
        JFiles.deleteIfExists(path.toNioPath)
        JFiles.deleteIfExists(path.toNioPath.getParent)
      }.void
    }

  test("write creates JSONL that decodes to DailyMetrics") {
    val date = LocalDate.of(2024, 10, 10)
    val metrics = List(
      DailyMetrics(CustomerId("c1"), date, Money(100L), 2L),
      DailyMetrics(CustomerId("c2"), date, Money(250L), 3L)
    )

    tempFile.use { path =>
      val sink = new FileMetricsSink[IO](path)

      for {
        _ <- sink.write(metrics)
        bytes <- Files[IO].readAll(path).compile.to(Array)
        text = new String(bytes, StandardCharsets.UTF_8)
        lines = text.linesIterator.toList.filter(_.nonEmpty)
        decoded = lines.traverse(decode[DailyMetrics])
      } yield decoded match
        case Left(err) =>
          fail(s"failed to decode metrics: $err")
        case Right(readMetrics) =>
          assertEquals(readMetrics, metrics)
    }
  }

  test("write appends when called multiple times") {
    val date = LocalDate.of(2024, 10, 11)
    val m1 = DailyMetrics(CustomerId("c1"), date, Money(50L), 1L)
    val m2 = DailyMetrics(CustomerId("c2"), date, Money(75L), 1L)

    tempFile.use { path =>
      val sink = new FileMetricsSink[IO](path)

      for {
        _ <- sink.write(List(m1))
        _ <- sink.write(List(m2))
        bytes <- Files[IO].readAll(path).compile.to(Array)
        text = new String(bytes, StandardCharsets.UTF_8)
        lines = text.linesIterator.toList.filter(_.nonEmpty)
        decoded = lines.traverse(decode[DailyMetrics])
      } yield decoded match
        case Left(err) =>
          fail(s"failed to decode metrics: $err")
        case Right(readMetrics) =>
          assertEquals(readMetrics, List(m1, m2))
    }
  }
