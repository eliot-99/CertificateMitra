#!/bin/bash
set -e
cd ~/workspace/certificatemintra-app
export JAVA_HOME=$HOME/workspace/tools/android-build/jdk; export PATH=$JAVA_HOME/bin:$PATH
M2=$HOME/workspace/tools/android-build/m2cache
CP=$(find $M2 -name '*.jar' | tr '\n' ':')$HOME/workspace/tools/android-build/sdk/platforms/android-34/android.jar:$HOME/workspace/tools/android-build/gradle-8.11.1/lib/kotlin-stdlib-2.0.20.jar:native/build/classes
mkdir -p qa/ui-v60 qa/bg-v30 qa/templates-v6 qa/place-v6
(cd native && zip -qr /tmp/cm-assets.zip assets)
rm -rf robo-test/classes && mkdir -p robo-test/classes
javac -encoding UTF-8 -cp "$CP" -d robo-test/classes $(find robo-test/src/test/java -name '*.java')
java -Drobolectric.dependency.repo.id=central -Drobolectric.dependency.repo.url=https://repo1.maven.org/maven2 \
 -Drobolectric.offline=true -Drobolectric.dependency.dir=$HOME/workspace/tools/android-build/robo-deps \
 -cp "robo-test/classes:$CP" org.junit.runner.JUnitCore com.certificatemintra.app.TemplateShotTest com.certificatemintra.app.UiShotTest com.certificatemintra.app.EdgeSmokeTest com.certificatemintra.app.V4Test com.certificatemintra.app.PlaceTest
