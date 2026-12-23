plugins { `java-library`; `maven-publish` }
publishing { publications.create<MavenPublication>("main") { from(components["java"]) } }
