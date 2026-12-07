import sbt.*
import sbt.Keys.*

object RunApplicationSettings extends AutoPlugin {
  override def projectSettings: Seq[Def.Setting[?]] =
    inConfig(Compile)(
      Seq(
        mainClass             := Some("com.aintcoin.Application"),
        discoveredMainClasses := (Compile / mainClass).value.toSeq,
        run / fork            := true
      )
    )
}
