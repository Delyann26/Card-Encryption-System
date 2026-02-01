package xml;
import model.UserStorage;
import java.beans.XMLDecoder;
import java.beans.XMLEncoder;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;


//Public no-argument constructor
//JavaBean-style getters and setters

public class XMLUtil {
    public static void serializeToXML(UserStorage storage, String fileName) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(fileName);
             XMLEncoder encoder = new XMLEncoder(fos)) {
            encoder.setExceptionListener(e -> System.out.println("Exception! :" + e));
            encoder.writeObject(storage);
        }
    }


    public static UserStorage deserializeFromXML(String fileName) throws IOException {
        try (FileInputStream fis = new FileInputStream(fileName);
             XMLDecoder decoder = new XMLDecoder(fis)) {
            Object obj = decoder.readObject();
            return (UserStorage) obj;
        } catch (ClassCastException e) {
            throw new IOException("XML does not contain a UserStorage object", e);
        }
    }
}
