.DEFAULT_GOAL := run

MVN := mvn --quiet --no-transfer-progress

INPUT ?=
CSV ?= monitor.csv
PERIOD ?= 5
SOURCE ?=
TARGET ?= locks.txt

.PHONY: run client server interactive once watch csv replace help compile build

run client interactive:
	@$(MVN) compile exec:java -Dexec.args="-i $(INPUT)"

server:
	@$(MVN) compile exec:java -Dexec.mainClass=remotelock.server.ServerMain

once:
	@$(MVN) compile exec:java -Dexec.args="-o $(INPUT)"

watch:
	@$(MVN) compile exec:java -Dexec.args="-w $(INPUT) -p $(PERIOD)"

csv:
	@$(MVN) compile exec:java -Dexec.args="-c $(if $(INPUT),$(INPUT),locks.txt) $(CSV) -p $(PERIOD)"

replace:
	@$(MVN) compile exec:java -Dexec.args="-r $(SOURCE) $(TARGET)"

help:
	@$(MVN) compile exec:java -Dexec.args="-h"

compile:
	@$(MVN) compile

build:
	@$(MVN) package

.PHONY: test
test:
	@$(MVN) test-compile
	@bash scripts/test-network.sh
