# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

University lab project for multi-agent systems using the JADE (Java Agent DEvelopment) framework. The project is in Russian (comments, UI labels, output messages). Located in `public/` subdirectory which is the actual Gradle project root.

## Build & Run Commands

All commands must be run from `public/` directory:

```bash
cd /home/daskis/maga/jade/public

./gradlew build                # Compile the project
./gradlew runPingPong          # Lab 1.1: Ping-Pong agents (A ↔ B)
./gradlew runJadeGui           # Lab 1.2: JADE GUI only
./gradlew runBookTrading       # Lab 2: Book trading (2 sellers + 1 buyer)
./gradlew clean                # Clean build artifacts
```

Manual launch pattern (after build):
```bash
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui -agents "name:package.ClassName"
```

## Architecture

- **Build**: Gradle 8.5, Java 11+ (source/target), JADE 4.6.0 jar in `public/lib/`
- **Source root**: `public/src/` (non-standard — configured via `sourceSets` in build.gradle)
- **Entry point**: Always `jade.Boot` — JADE platform bootstraps and creates agents by class name

### Agent packages

| Package | Class | Role |
|---------|-------|------|
| `A` | `AMain` | Sends "Ping" to all non-system agents via AMS lookup, receives replies (CyclicBehaviour) |
| `B` | `BClass` | Receives messages, replies with "Pong" (CyclicBehaviour) |
| `bookTrading` | `BookBuyerAgent` | Searches DF for sellers every 60s (TickerBehaviour), runs FIPA Contract Net negotiation (custom `RequestPerformer` Behaviour with step-based state machine) |
| `bookTrading` | `BookSellerAgent` | Registers "book-selling" service in DF, handles CFP → PROPOSE/REFUSE and ACCEPT_PROPOSAL → INFORM/FAILURE via two CyclicBehaviours |
| `bookTrading` | `BookSellerGui` | Swing JFrame for adding books to seller's catalogue at runtime |

### Key JADE patterns used

- **Directory Facilitator (DF)**: Sellers register as "book-selling" service; buyers discover sellers via DF search
- **ACL messaging**: CFP/PROPOSE/ACCEPT_PROPOSAL/INFORM protocol for contract-net negotiation
- **MessageTemplate**: Used for filtering messages by performative, conversation-id, and in-reply-to
- **Behaviours**: OneShotBehaviour, CyclicBehaviour, TickerBehaviour, and custom multi-step Behaviour with `step` counter and `done()` check

### BookTrading negotiation flow

1. Buyer sends `CFP` with book title to all sellers found in DF
2. Sellers reply `PROPOSE` (with price) or `REFUSE`
3. Buyer picks lowest price, sends `ACCEPT_PROPOSAL` to best seller
4. Seller removes book from catalogue, replies `INFORM` (success) or `FAILURE` (already sold)

## Conventions

- All user-facing strings are in Russian
- Agent classes extend `jade.core.Agent`, override `setup()` and `takeDown()`
- Package names match directory structure under `src/` (e.g., `package bookTrading` → `src/bookTrading/`)
- New agents should be added as new packages under `src/` with corresponding Gradle `JavaExec` tasks in `build.gradle`
