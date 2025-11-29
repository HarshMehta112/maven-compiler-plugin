# Fix for Empty Source Files Issue

## Problem
Empty Java source files were being incorrectly marked as stale by the maven-compiler-plugin, causing unnecessary recompilation during incremental builds. This occurred because empty files have no corresponding class files in the output directory, which the stale detection algorithm interpreted as a sign that the files needed recompilation.

## Solution
The fix was implemented in the `PathFilter.java` class by adding logic to skip empty or whitespace-only source files during the file tree walk:

### Changes Made

#### 1. PathFilter.java
**Location**: `src/main/java/org/apache/maven/plugin/compiler/PathFilter.java`

**Modified Method**: `visitFile(Path file, BasicFileAttributes attrs)`
- Added a check to skip files that are empty or contain only whitespace characters
- This prevents empty files from being added to the list of source files to compile

**New Method**: `isEmptyOrWhitespaceOnly(Path file)`
- Checks if a file contains only whitespace characters or is completely empty
- Returns `true` if the file should be skipped, `false` otherwise
- Efficiently reads the file character by character

**Code Changes**:
```java
@Override
public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
    if (matchers.matches(file)) {
        // Skip empty or whitespace-only source files to prevent them from being
        // incorrectly marked as stale in incremental compilation
        if (attrs.size() > 0 && !isEmptyOrWhitespaceOnly(file)) {
            sourceFiles.add(new SourceFile(
                    sourceRoot,
                    file,
                    attrs,
                    (incrementalExcludeMatchers != null) && incrementalExcludeMatchers.matches(file)));
        }
    }
    return FileVisitResult.CONTINUE;
}

private static boolean isEmptyOrWhitespaceOnly(Path file) throws IOException {
    try (var reader = Files.newBufferedReader(file)) {
        int c;
        while ((c = reader.read()) != -1) {
            if (!Character.isWhitespace(c)) {
                return false;
            }
        }
    }
    return true;
}
```

### 2. Integration Test
**Location**: `src/it/MCOMPILER-empty-source-files/`

**Test Structure**:
- `EmptyFile.java` - Completely empty file (0 bytes)
- `WhitespaceOnlyFile.java` - File containing only whitespace characters
- `MyClass.java` - Normal Java class for comparison
- `verify.groovy` - Verification script to ensure:
  1. Normal class is compiled successfully
  2. Empty files don't generate class files
  3. Second compile doesn't trigger unnecessary recompilation

**Test Configuration** (`invoker.properties`):
```properties
invoker.maven.version = 4.0.0-rc-4+
invoker.goals = clean compile compile
```

The test runs compile twice to verify that incremental compilation works correctly and doesn't falsely detect empty files as stale.

### 3. Build Configuration Updates

#### pom.xml
**Spotless Exclusion**:
```xml
<excludes>
  <exclude>src/it/MCOMPILER-empty-source-files/**/*.java</exclude>
</excludes>
```
This prevents the code formatter from attempting to format intentionally empty test files.

**Apache RAT Exclusion**:
```xml
<plugin>
  <groupId>org.apache.rat</groupId>
  <artifactId>apache-rat-plugin</artifactId>
  <configuration>
    <excludes>
      <exclude>src/it/MCOMPILER-empty-source-files/src/main/java/foo/EmptyFile.java</exclude>
      <exclude>src/it/MCOMPILER-empty-source-files/src/main/java/foo/WhitespaceOnlyFile.java</exclude>
    </excludes>
  </configuration>
</plugin>
```
This excludes empty test files from license header checking.

## Benefits
1. **No False Positives**: Empty source files no longer trigger unnecessary recompilation
2. **Better Performance**: Reduces build times for projects with accidental empty .java files
3. **Cleaner Logs**: Eliminates confusing stale detection messages for empty files
4. **Backward Compatible**: The change doesn't affect normal source files

## Testing
To run the integration test:
```bash
mvn verify -Prun-its -Dinvoker.test=MCOMPILER-empty-source-files
```

**Requirements**:
- Maven 4.0.0-rc-4 or later (as required by the plugin itself)

## Notes
- The fix handles both completely empty files and files containing only whitespace (spaces, tabs, newlines)
- The implementation is efficient, avoiding unnecessary processing of empty files
- The fix aligns with the principle that empty source files shouldn't produce output and therefore shouldn't be considered for compilation

