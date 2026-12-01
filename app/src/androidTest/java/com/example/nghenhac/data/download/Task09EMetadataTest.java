package com.example.nghenhac.data.download;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.nghenhac.app.MusicApplication;
import com.example.nghenhac.data.database.MusicDatabase;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class Task09EMetadataTest {
    private final MusicApplication app=MusicApplication.from(InstrumentationRegistry.getInstrumentation().getTargetContext());
    private byte[] bytes(File file)throws Exception{
        try(var in=new FileInputStream(file)){return read(in);}
    }
    private byte[] read(InputStream in)throws Exception{
        var out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toByteArray();
    }
    private void le(OutputStream out,int value,int count)throws Exception{for(int i=0;i<count;i++)out.write(value>>>(8*i));}
    private void wave(File file)throws Exception{
        int samples=22050,body=samples*4;
        try(var out=new FileOutputStream(file)){
            out.write("RIFF".getBytes());le(out,body+36,4);out.write("WAVEfmt ".getBytes());le(out,16,4);le(out,1,2);le(out,2,2);
            le(out,44100,4);le(out,44100*4,4);le(out,4,2);le(out,16,2);out.write("data".getBytes());le(out,body,4);
            for(int i=0;i<samples;i++){short value=(short)(Math.sin(i*2*Math.PI*440/44100)*1000);le(out,value,2);le(out,value,2);}
        }
    }
    private void metadata(File file,byte[] expected)throws Exception{
        var tags=new android.media.MediaMetadataRetriever();
        try{
            tags.setDataSource(file.getAbsolutePath());
            assertEquals("Metadata input",tags.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE));
            assertEquals("Artist 09E",tags.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST));
            assertEquals("Album 09E",tags.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM));
            assertArrayEquals(expected,tags.getEmbeddedPicture());
        }finally{tags.release();}
    }
    @Test public void embeddedArtworkSurvivesConversionAndOriginalMp3RemainsByteIdentical()throws Exception{
        // Owned subsecond test data, solely for metadata/engine regression, never live download acceptance.
        File wav=File.createTempFile("09e-meta",".wav",app.getCacheDir());
        File raw=File.createTempFile("09e-meta",".mp3",app.getCacheDir());
        File converted=File.createTempFile("09e-meta-out",".mp3",app.getCacheDir());
        File directory=new File(app.getFilesDir(),"Music/NgheNhac");assertTrue(directory.isDirectory() || directory.mkdirs());
        File tagged=new File(directory,"09e-owned-metadata-"+UUID.randomUUID()+".mp3");
        File aliasFile=new File(directory,"09e-owned-alias-"+UUID.randomUUID()+".mp3");
        File cache=new File(app.getCacheDir(),"09e-meta-"+UUID.randomUUID());assertTrue(cache.mkdirs());
        var room=androidx.room.Room.inMemoryDatabaseBuilder(app,MusicDatabase.class).build();
        DownloadTask saved=null;
        try{
            wave(wav);
            var sourceTags=new DownloadTask();sourceTags.title="Metadata input";sourceTags.artist="Artist 09E";sourceTags.album="Album 09E";
            new AudioConverter().convert(wav,raw,sourceTags,()->false,(a,b)->{});
            var bitmap=android.graphics.Bitmap.createBitmap(12,12,android.graphics.Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(android.graphics.Color.rgb(20,170,70));
            var picture=new ByteArrayOutputStream();bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,picture);bitmap.recycle();byte[] artwork=picture.toByteArray();
            byte[] original=bytes(raw);int offset=0;
            if(original[0]=='I' && original[1]=='D' && original[2]=='3')offset=10+((original[6]&127)<<21|(original[7]&127)<<14|(original[8]&127)<<7|(original[9]&127));
            var writeTags=AudioConverter.class.getDeclaredMethod("writeTags",OutputStream.class,DownloadTask.class,byte[].class);writeTags.setAccessible(true);
            try(var out=new FileOutputStream(tagged)){writeTags.invoke(null,out,sourceTags,artwork);out.write(original,offset,original.length-offset);}
            metadata(tagged,artwork); // Verify fixture with Android before using it.
            var task=new DownloadTask();task.title="Fallback";
            new AudioConverter().convert(tagged,converted,task,()->false,(a,b)->{});
            metadata(converted,artwork);new DownloadFileStore(app).validate(converted,task);
            assertEquals("Album 09E",task.album);
            var uri=androidx.core.content.FileProvider.getUriForFile(app,app.getPackageName()+".downloadfiles",tagged);
            var source=DownloadSourceResolver.localFile(uri,tagged.getName());
            var repository=new DownloadRepository(app,room.downloads(),cache);
            var done=new AtomicBoolean();
            repository.submit(source,id->{},()->done.set(true));
            long until=android.os.SystemClock.elapsedRealtime()+10000;
            while(!done.get() && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(40);
            assertTrue(done.get());saved=room.downloads().bySource(source.key());assertNotNull(saved);assertEquals(DownloadTask.COMPLETED,saved.state);
            assertEquals("Metadata input",saved.title);assertEquals("Artist 09E",saved.artist);assertEquals("Album 09E",saved.album);
            try(var in=app.getContentResolver().openInputStream(android.net.Uri.parse(saved.localUri))){assertNotNull(in);assertArrayEquals(bytes(tagged),read(in));}
            assertTrue(new DownloadFileStore(app).published(saved));assertEquals(0,cache.list().length);
            try(var out=new FileOutputStream(aliasFile)){out.write(bytes(tagged));}
            var aliasUri=androidx.core.content.FileProvider.getUriForFile(app,app.getPackageName()+".downloadfiles",aliasFile);
            var aliasSource=DownloadSourceResolver.localFile(aliasUri,aliasFile.getName());
            assertNotEquals(source.key(),aliasSource.key());
            done.set(false);repository.submit(aliasSource,id->{},()->done.set(true));
            until=android.os.SystemClock.elapsedRealtime()+10000;
            while(!done.get() && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(40);
            assertTrue(done.get());var alias=room.downloads().bySource(aliasSource.key());
            assertNotNull(alias);assertEquals(saved.localUri,alias.localUri);
            assertEquals(2,room.downloads().completed().size());assertEquals(1,repository.localTracks().size());
            var deleted=new AtomicBoolean();repository.delete(alias,deleted::set);
            until=android.os.SystemClock.elapsedRealtime()+5000;
            while(!deleted.get() && android.os.SystemClock.elapsedRealtime()<until)Thread.sleep(40);
            assertTrue(deleted.get());assertTrue(room.downloads().completed().isEmpty());saved=null;
            assertTrue(tagged.isFile());assertTrue(aliasFile.isFile());
            android.util.Log.i("Task09E","CONTENT_DEDUP_TEST differentInputs=true identicalBytes=true sharedMediaStoreFile=true libraryOneItem=true explicitDeleteRetiresAliases=true originalInputsPreserved=true");
            android.util.Log.i("Task09E","METADATA originalMp3ByteIdentical=true title=true artist=true album=true embeddedArtworkAfterConversion=true controlledFixtureOnly=true");
        }finally{
            if(saved!=null && saved.localUri!=null)new DownloadFileStore(app).delete(saved.localUri);
            room.close();wav.delete();raw.delete();converted.delete();tagged.delete();aliasFile.delete();cache.delete();
        }
    }
}
