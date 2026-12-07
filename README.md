# Distributed Systems Exam

Open the root pom.xml in IntelliJ and select JDK 21. This parent POM manages Spring Boot, Spring Cloud and Axon versions. Add the service modules and their dependencies once the exam subject is available. Kafka, Kafka Streams, Axon and the other practice dependencies are cached on the prepared machine.

Verify the parent project offline:

    ./mvnw -o clean verify

Start the frontend with `cd frontend && npm run dev`. Its entry page is blank.

Edit rapport/rapport.tex for the title, author and report text. Drop screenshots in rapport/figures/ and run `./rapport/compile.sh` from the project root. PNG, JPEG and PDF files appear in filename order, with captions derived from their names. Use names such as `01_Discovery dashboard.png`. The result is rapport/rapport.pdf.
For automatic rebuilds while writing or adding screenshots, leave `./rapport/compile.sh --watch` running.
