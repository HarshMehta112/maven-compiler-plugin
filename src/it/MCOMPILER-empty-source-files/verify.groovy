/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

// Verify that:
// 1. The normal class file is compiled successfully
assert new File( basedir, "target/classes/foo/MyClass.class" ).exists();

// 2. No class files are created for empty source files
assert !new File( basedir, "target/classes/foo/EmptyFile.class" ).exists();
assert !new File( basedir, "target/classes/foo/WhitespaceOnlyFile.class" ).exists();

// 3. The second compile should not recompile everything (incremental compilation works)
// Check the build log for the second compile invocation
content = new File( basedir, 'build.log' ).text;

// Split by the compile goal executions
def compileExecutions = content.split("maven-compiler-plugin:[^:]+:compile")

// We should have at least 2 compile executions (after the split, there's an initial part + 2 compile parts)
assert compileExecutions.size() >= 3 : "Expected at least 2 compile executions, found ${compileExecutions.size() - 1}"

// The second compile execution should indicate that nothing needs to be recompiled
def secondCompile = compileExecutions[2]
assert secondCompile.contains("Nothing to compile") || secondCompile.contains("all classes are up to date") :
    "Second compile should not recompile sources, but it did"

println "Test passed: Empty source files are properly ignored and don't cause unnecessary recompilation"

