.DEFAULT_GOAL := run

MVN := mvn --quiet --no-transfer-progress

INPUT ?= data/locks.txt
CSV ?= data/changes.csv
PERIOD ?= 5
SOURCE ?=

.PHONY: run interactive once watch csv replace help compile build

run: interactive

interactive:
	@$(MVN) compile exec:java -Dexec.args="-i $(INPUT)"

once:
	@$(MVN) compile exec:java -Dexec.args="-o $(INPUT)"

watch:
	@$(MVN) compile exec:java -Dexec.args="-w $(INPUT) -p $(PERIOD)"

csv:
	@$(MVN) compile exec:java -Dexec.args="-c $(INPUT) $(CSV) -p $(PERIOD)"

replace:
	@$(MVN) compile exec:java -Dexec.args="-r $(SOURCE) $(INPUT)"

help:
	@$(MVN) compile exec:java -Dexec.args="-h"

compile:
	@$(MVN) compile

build:
	@$(MVN) package
