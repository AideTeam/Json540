# Json540

A simple Json library for Java.

## Requirements
 - JDK 21 or newer
 - HighIq

## Build

```bash
./gradlew build
```

## Test

```bash
./gradlew test
```

## Usage

The API follows [JEP 540: Simple JSON API](https://openjdk.org/jeps/540), repackaged
as `dev.aide.json` rather than `jdk.incubator.json`.

```java
import dev.aide.json.Json;
import dev.aide.json.JsonValue;
import dev.aide.json.JsonObject;
import dev.aide.json.JsonArray;
import dev.aide.json.JsonString;
import java.util.List;
import java.util.Map;

JsonValue v = Json.parse("{\"providers\":[\"SUN\",\"SunRsaSign\"]}");
String first = v.get("providers").get(0).asString();

String out = JsonObject.of(Map.of("providers",
        JsonArray.of(List.of(JsonString.of("SUN"), JsonString.of("SunRsaSign"))))).toString();
```

Parsing is strict per RFC 8259: comments, trailing commas, leading zeros, and
duplicate member names are rejected. Two policy choices worth noting:

 - Unpaired surrogates are accepted, because the RFC 8259 grammar permits them,
   and are escaped as `\uXXXX` when generating JSON text.
 - Numeric exponents are accepted up to the range `BigDecimal` can represent
   losslessly; larger exponents are rejected with a `JsonParseException`.

Parsed values retain their path from the document root and their source line and
position, so `JsonValueException` messages from access and conversion methods
include both, which values constructed directly by application code do not.

Beyond JEP 540, this library also offers `Json.parse(CharSequence)`, public
constructors/factories, and the `JsonNumber.asBigDecimal()` /
`JsonNumber.asBigInteger()` convenience accessors.

## CLI validator

### valid JSON

```bash
cat test.json | java -jar Json540-1.0.0.jar
```

The CLI reads stdin as strict UTF-8 (malformed bytes are an I/O error) and
ignores a leading UTF-8 byte order mark.

#### Windows

```Bash
type test.json | java -jar Json540-1.0.0.jar
```

### Exit code

 - 0: valid Json
 - 3: Json syntax / validation error
 - 4: I/O error (including malformed UTF-8)

## License

MIT

## Import

```Groovy
//Jitpack
implementation "ci.pc.aide:Json540:1.0.0" 
//or
implementation "com.github.AideTeam:Json540:1.0.0"
```
