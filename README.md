## Innovative Contraptions

This is a cleanroom implementation of the ever loved IC2 mod. 

## Addon EU API

Package `me.almana.innovativecontraptions.api.energy`. Depend on the `api` classifier jar at compile time and the full mod at runtime. The version is `<mod_version>+<minecraft_version>`, e.g. `1.0.0+26.1.2`:

```kotlin
compileOnly("me.almana:innovativecontraptions:<version>:api")
runtimeOnly("me.almana:innovativecontraptions:<version>")
```

| Type | Use |
|---|---|
| `EuCapabilities.BLOCK` | `BlockCapability<EuHandler, Direction>` (`innovativecontraptions:eu_handler`). Null side = whole storage. |
| `EuCapabilities.ITEM` | `ItemCapability<EuItemHandler, ItemAccess>` (`innovativecontraptions:eu_item_handler`). |
| `EuHandler` | `insert(amount, voltage, tx)`, `extract(amount, tx)`, `getInputVoltage()` / `getOutputVoltage()` (0 = side does not accept / emit), `getOutputPackets()`. |
| `EuItemHandler` | `charge(amount, chargerTier, ignoreTransferLimit, tx)`, `discharge(amount, receiverTier, ignoreTransferLimit, tx)`, `getTier()` (1 = LV ... 5 = IV). |
| `SimpleEuHandler`, `SimpleEuItemHandler` | Ready-made transactional handlers. |
| `EuJournal` | Journals one `int` field; runs your callback (e.g. `setChanged`) once on root commit. |
| `EuTransfer.move(from, to, amount, voltage, loss, tx)` | Atomic transfer between two handlers. |

Voltages: LV 32, MV 128, HV 512, EV 2048, IV 8192.

Rules:
1. Mutate only journaled state inside `insert`/`extract`; no world changes in a transaction.
2. `insert` must return 0 when `voltage > getInputVoltage()`. Innovative Contraptions' cables decide what blows up.
3. Call `level.invalidateCapabilities(pos)` when a side starts or stops accepting/emitting EU.
4. IC cables and IC blocks in direct contact pull from your sources and push into your sinks. Transfers between two addon blocks are yours to run (`EuTransfer.move`).
5. Server thread only.
6. `extract` is not capped per tick. When pulling from an IC block yourself, take at most `getOutputVoltage() * getOutputPackets()` per tick.
7. `SimpleEuItemHandler` only charges and discharges single-item stacks.

On 1.21.1 the transaction classes are `me.almana.innovativecontraptions.compat.transfer.transaction.*` (shipped in the api jar).
