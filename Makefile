.DEFAULT_GOAL := run

MVN := mvn --quiet --no-transfer-progress

.PHONY: run client server interactive once help compile build

run client interactive:
	@$(MVN) compile exec:java -Dexec.args="-i"

server:
	@$(MVN) compile exec:java -Dexec.mainClass=remotelock.server.ServerMain

once:
	@$(MVN) compile exec:java -Dexec.args="-o"

help:
	@$(MVN) compile exec:java -Dexec.args="-h"

compile:
	@$(MVN) compile

build:
	@$(MVN) package
