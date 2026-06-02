# Watcher Mod — architektura horror update

## Warstwy

```
pl.jastk.watcher
├── WatcherMod              — rejestracja encji, dźwięków, sieci
├── registry/ModSounds      — niestandardowe SoundEvent
├── network/                — SyncHorrorPacket (fear, hunt timer, anomaly)
├── core/
│   ├── FearSystem          — ukryty poziom strachu per gracz
│   ├── HuntTimerSystem     — 30s polowanie + finał
│   └── WatcherMessages     — pule komunikatów PL/EN
├── entity/
│   ├── WatcherEntity       — AI, szarża, teleport, iluzje flag
│   ├── WatcherQueries      — szukanie prawdziwego Watchera
│   └── IllusionManager     — pierścień 3–8 kopii
├── world/
│   ├── WorldHauntEffects   — tymczasowe zmiany bloków + restore
│   └── AnimalPanicSystem   — panika zwierząt w promieniu ~52
├── event/WatcherWorldEvents — spawn, tick świata, haunty
├── client/
│   ├── WatcherModel        — wysoki model, długie ręce, animacje
│   ├── WatcherRenderer     — skala, świecące oczy
│   ├── WatcherClientEvents — HUD, jumpscare, shake
│   ├── ClientHorrorState   — stan z pakietu
│   └── BlockbenchModelBridge — hook pod przyszły model GEO
└── util/SoundUtil          — fallback na vanilla
```

## Przepływ polowania (Hunt)

1. `HuntTimerSystem` losuje start gdy Watcher blisko + fear wystarczający.
2. 600 ticków: nasilone haunty, iluzje, komunikaty, dźwięki.
3. `WatcherNetwork` synchronizuje timer i fear do klienta.
4. Koniec: atak (charge) / zniknięcie / teleport za gracza.

## Fear

Rośnie: widok Watchera, haunty, start polowania.  
Wpływa: cooldown hauntów, szansa iluzji, agresywność szarży, częstotliwość komunikatów.

## Iluzje

`isIllusion()` na encji — 1 HP, bez stalk AI, znika po trafieniu.  
Prawdziwy Watcher może być przeniesiony na jedną pozycję w pierścieniu.

## Świat (tymczasowo)

`WorldHauntEffects` zapisuje `BlockState` + czas przywrócenia — bez trwałego griefingu.
