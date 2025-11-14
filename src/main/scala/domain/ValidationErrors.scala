package domain

sealed trait ValidationError derives CanEqual

final case class InvalidId(msg: String) extends ValidationError
final case class InvalidAmount(msg: String) extends ValidationError
final case class InvalidTimestamp(msg: String) extends ValidationError
