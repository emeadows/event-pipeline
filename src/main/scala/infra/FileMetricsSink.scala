package infra

import algebra.MetricsSink
import cats.effect.kernel.Async
import cats.syntax.all.*
import domain.DailyMetrics
import fs2.Stream
import fs2.io.file.{Files, Path, Flags}
import io.circe.generic.auto.*
import io.circe.syntax.*

/** Write daily metrics as JSON lines to a file. */
final class FileMetricsSink[F[_]: Async](
    path: Path
) extends MetricsSink[F]:

  /** Append metrics as JSONL to the target file. */
  override def write(metrics: List[DailyMetrics]): F[Unit] =
    val lines = metrics.map(m => m.asJson.noSpaces + "\n")
    Stream
      .emits(lines)
      .through(fs2.text.utf8.encode)
      .through(Files[F].writeAll(path, Flags.Append))
      .compile
      .drain

object FileMetricsSink:

  def toPath[F[_]: Async](path: String): FileMetricsSink[F] =
    new FileMetricsSink[F](Path(path))
