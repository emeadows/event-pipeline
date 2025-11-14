package algebra

import fs2.Stream

/** Source of raw transaction lines. */
trait TransactionSource[F[_]]:

  /** Stream raw CSV lines including header. */
  def stream: Stream[F, String]
