package com.mawaqiti.prayertimes.engine
import android.content.Context
import java.io.File
import java.security.MessageDigest

/** Verified local cache for DEM files. A DEM decoder and a licensed tile downloader are separate modules. */
class TerrainTileStore(context:Context) {
 private val root=File(context.filesDir,"terrain-dem").apply{mkdirs()}
 data class TileInfo(val key:String,val file:File,val sha256:String,val bytes:Long)
 fun put(key:String,source:File):TileInfo {
  require(key.matches(Regex("[A-Za-z0-9_-]+")) && source.isFile)
  val target=File(root,"$key.dem"); source.copyTo(target,true)
  val hash=hash(target); File(root,"$key.sha256").writeText(hash)
  return TileInfo(key,target,hash,target.length())
 }
 fun get(key:String):TileInfo? {
  if(!key.matches(Regex("[A-Za-z0-9_-]+")))return null
  val file=File(root,"$key.dem"); val side=File(root,"$key.sha256")
  if(!file.isFile||!side.isFile)return null
  val actual=hash(file)
  if(actual!=side.readText().trim()){file.delete();side.delete();return null}
  return TileInfo(key,file,actual,file.length())
 }
 fun keys():List<String> = root.listFiles()?.filter{it.extension=="dem"}?.map{it.nameWithoutExtension}?.sorted()?:emptyList()
 fun delete(key:String):Boolean { val removed=File(root,"$key.dem").delete();File(root,"$key.sha256").delete();return removed }
 private fun hash(file:File):String=MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString(""){"%02x".format(it)}
}