import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;

// Run offline from the project root with java tests/CheckGpx.java.
class CheckGpx {
    public static void main(String[] args) throws Exception {
        var schema = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        schema.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        schema.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var validator = schema.newSchema(Path.of(".reference/gpx.xsd").toFile()).newValidator();
        int count = 0;
        try (var files = Files.newDirectoryStream(Path.of("activities/gpx"), "*.gpx")) {
            for (var file : files) {
                validator.validate(new StreamSource(file.toFile()));
                count++;
            }
        }
        if (count == 0) throw new IllegalStateException("Export a trip before validating");
        System.out.println("GPX 1.1 documents validated locally: " + count);
    }
}
