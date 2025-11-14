package infra

import algebra.TransactionSource
import cats.effect.kernel.Async
import fs2.Stream
import fs2.io.file.{Files, Path}

/** Read raw transaction lines from a file. */
final class FileTransactionSource[F[_]: Async](
    path: Path
) extends TransactionSource[F]:

  /** Stream non-empty lines from the configured CSV file. */
  override def stream: Stream[F, String] =
    Files[F]
      .readAll(path)
      .through(fs2.text.utf8.decode)
      .through(fs2.text.lines)
      .filter(_.nonEmpty)

object FileTransactionSource:

  def fromPath[F[_]: Async](path: String): FileTransactionSource[F] =
    new FileTransactionSource[F](Path(path))
