.DEFAULT_GOAL := run

MVN := mvn --quiet --no-transfer-progress

.PHONY: run

run:
	@$(MVN) compile exec:java
