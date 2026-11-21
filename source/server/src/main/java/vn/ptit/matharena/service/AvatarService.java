package vn.ptit.matharena.service;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import vn.ptit.matharena.dto.ApiException;
import vn.ptit.matharena.repository.UserRepository;

/** Store only decoded/re-encoded PNGs; original filenames and uploaded metadata are discarded. */
@Service
public class AvatarService {
    private static final long MAX_BYTES=2*1024*1024;
    private final Path directory;private final AccountService accounts;private final UserRepository users;
    public AvatarService(@Value("${arena.avatar-directory:./uploads/avatars}") String directory,AccountService accounts,UserRepository users){this.directory=Path.of(directory).toAbsolutePath().normalize();this.accounts=accounts;this.users=users;}
    public synchronized Map<String,Object> upload(long userId,MultipartFile file){
        if(file==null||file.isEmpty())throw ApiException.bad("Hãy chọn một ảnh PNG hoặc JPEG.");
        if(file.getSize()>MAX_BYTES)throw new ApiException(413,"Ảnh đại diện không được vượt quá 2 MB.");
        BufferedImage source;
        try(ImageInputStream input=ImageIO.createImageInputStream(new ByteArrayInputStream(file.getBytes()))){
            Iterator<ImageReader> readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw ApiException.bad("File không phải ảnh PNG hoặc JPEG hợp lệ.");
            ImageReader reader=readers.next();
            try{
                String format=reader.getFormatName().toLowerCase(Locale.ROOT);
                if(!Set.of("png","jpeg","jpg").contains(format))throw ApiException.bad("Chỉ hỗ trợ ảnh PNG hoặc JPEG.");
                reader.setInput(input,true,true);int width=reader.getWidth(0),height=reader.getHeight(0);
                if(width<1||height<1||width>4096||height>4096)throw ApiException.bad("Kích thước ảnh tối đa 4096 × 4096 pixel.");
                source=reader.read(0);if(source==null)throw ApiException.bad("Không đọc được ảnh đã chọn.");
            }finally{reader.dispose();}
        }catch(ApiException e){throw e;}catch(IOException|RuntimeException e){throw ApiException.bad("File ảnh bị lỗi hoặc không đúng định dạng PNG/JPEG.");}
        String filename=UUID.randomUUID()+".png";Path target=directory.resolve(filename);Path temporary=null;
        String previous=users.findById(userId).orElseThrow(ApiException::missing).avatar;
        try{
            Files.createDirectories(directory);temporary=Files.createTempFile(directory,"avatar-",".tmp");
            BufferedImage normalized=new BufferedImage(512,512,BufferedImage.TYPE_INT_ARGB);
            var graphics=normalized.createGraphics();
            try{graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);int side=Math.min(source.getWidth(),source.getHeight());int x=(source.getWidth()-side)/2,y=(source.getHeight()-side)/2;graphics.drawImage(source,0,0,512,512,x,y,x+side,y+side,null);}finally{graphics.dispose();source.flush();}
            try{if(!ImageIO.write(normalized,"png",temporary.toFile()))throw new IOException("PNG encoder unavailable");}finally{normalized.flush();}
            Files.move(temporary,target);Map<String,Object> result=accounts.setAvatar(userId,"/api/avatars/"+filename);
            if(previous!=null&&previous.startsWith("/api/avatars/")){String old=previous.substring("/api/avatars/".length());if(validName(old))try{Files.deleteIfExists(directory.resolve(old));}catch(IOException ignored){}}
            return result;
        }catch(IOException e){deleteQuietly(target);throw new ApiException(500,"Chưa lưu được ảnh. Vui lòng thử lại.");}
        catch(RuntimeException e){deleteQuietly(target);throw e;}
        finally{if(temporary!=null)deleteQuietly(temporary);}
    }
    public Resource image(String filename){
        if(!validName(filename))throw ApiException.missing();Path file=directory.resolve(filename).normalize();
        if(!file.startsWith(directory)||!Files.isRegularFile(file))throw ApiException.missing();return new FileSystemResource(file);
    }
    private boolean validName(String value){return value.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.png");}
    private void deleteQuietly(Path value){try{Files.deleteIfExists(value);}catch(IOException ignored){}}
}
