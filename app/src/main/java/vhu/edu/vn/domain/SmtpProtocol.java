package vhu.edu.vn.domain;
import java.io.*;
public final class SmtpProtocol {
    private SmtpProtocol() {}
    public static void expect(BufferedReader reader,int expected) throws IOException {
        for(int count=0;count<100;count++) {
            String line=reader.readLine();
            if(line==null || line.length()<3) throw new IOException("Máy chủ email đóng kết nối");
            if(!line.substring(0,3).equals(String.valueOf(expected))) throw new IOException("Máy chủ từ chối yêu cầu email");
            if(line.length()==3 || line.charAt(3)==' ') return;
            if(line.charAt(3)!='-') throw new IOException("Phản hồi email không hợp lệ");
        }
        throw new IOException("Phản hồi email quá dài");
    }
}
