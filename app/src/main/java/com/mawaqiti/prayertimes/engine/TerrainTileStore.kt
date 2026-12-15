package com.mawaqiti.prayertimes.engine
import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/** Verified local cache for DEM files. A DEM decoder and a licensed tile downloader are separate modules. */
class TerrainTileStore(context:Context) {
 private val root=File(context.filesDir,"terrain-dem").apply{mkdirs()}
 data class TileInfo(val key:String,val file:File,val sha256:String,val bytes:Long)
 fun put(key:String,source:File):TileInfo {
  require(validKey(key) && source.isFile)
  val target=File(root,"$key.dem"); source.copyTo(target,true)
  val hash=hash(target); File(root,"$key.sha256").writeText(hash)
  return TileInfo(key,target,hash,target.length())
 }
 fun get(key:String):TileInfo? {
  if(!validKey(key))return null
  val file=File(root,"$key.dem"); val side=File(root,"$key.sha256")
  if(!file.isFile||!side.isFile)return null
  val actual=hash(file)
  if(actual!=side.readText().trim()){file.delete();side.delete();return null}
  return TileInfo(key,file,actual,file.length())
 }
 fun keys():List<String> = root.listFiles()?.filter{it.extension=="dem"}?.map{it.nameWithoutExtension}?.sorted()?:emptyList()
 fun delete(key:String):Boolean { if(!validKey(key))return false;val removed=File(root,"$key.dem").delete();File(root,"$key.sha256").delete();return removed }
 private fun validKey(key:String)=key.matches(Regex("[A-Za-z0-9_-]+"))
 private fun hash(file:File):String {
  val digest=MessageDigest.getInstance("SHA-256")
  FileInputStream(file).buffered().use { input ->
   val buffer=ByteArray(64*1024)
   while(true){val n=input.read(buffer);if(n<0)break;digest.update(buffer,0,n)}
  }
  return digest.digest().joinToString(""){"%02x".format(it)}
 }
}