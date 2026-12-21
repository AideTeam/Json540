# Json540

A simple Json library for Java

## Requirements
 - JDK 21 or newer
 - HighIq
 
## Build

```bash
./gradlew build
```

## Usage

Basically the same as Jep 540

## CLI validator

### valid JSON

```bash
cat test.json | java -jar Json540-1.0.2.jar
```

#### Windows

```Bash
type test.json | java -jar Json540-1.0.2.jar
```

### Exit code

 - 0: valid Json
 - 3: Json syntax / validation error
 - 4: I/O error

## License

MIT

## Import

```Groovy
//Jitpack
implementation "ci.pc.aide:Json540:1.0.0" 
//or
implementation "com.github.AideTeam:Json540:1.0.0"
```
