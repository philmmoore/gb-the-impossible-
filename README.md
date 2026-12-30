# The Impossible

Native Android game. Pick a character, clear harder and harder obbies, collect every coin, touch the check mark, then run on the treadmill until you hit the speed goal.

## Characters

- Girls: Lindsay, Jew, Grace, Charlotte — brown hair, pink clothes, glasses
- Boys: Bob, Harry, Joseph — brown hair

## Levels

1. Easy — collect 1K, then run until 1K speed
2. Medium — collect 50K, then run until 50K speed
3. Hard — collect 100K, then run until 100K speed
4. Impossible — collect 1M, then run until 1M speed

After Impossible, free play unlocks so you can keep playing the games and the obbies.

## Build

```bash
./gradlew assembleDebug testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
