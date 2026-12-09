# B7 – Failure Catalogue: Chat Memory Collision

**Member:** Muhammad Nabil Bukhari Bin Jamaluddin

**Component:** B5 – Chat Memory

**Date:** 9 December 2026

## 1. Failure Description
I was verifying my tests when the latest test I added, called `preventsMemoryCollisionsBetweenDifferentUserIds()`, failed. This test was designed to check whether two user IDs that were similar, yet distinct from each other, were able to maintain completely separate conversation histories. When I ran the application and did some tests, I noticed that the agent was returning a history for a different user ID than the one I was looking for. Like I was looking for `user/01`'s history, it instead returned `user_01`'s history.
## 2. Trace Excerpt

**Source:** `runtime/traces/trace-2026-12-09.jsonl`

**Date:** 9 December 2026

**Relevant sequences:** 16, 20, 24 and 25

| Sequence | Event | Message Count | Extracted Message |
|----------|-------|---------------|-------------------|
| 16 | model.request | 2 | Remember that my preferred grooming day is Monday. |
| 20 | model.request | 4 | Remember that my preferred grooming day is Friday. |
| 24 | model.request | 6 | What is my preferred grooming day? |
| 25 | model.response | N/A | Your preferred grooming day is Friday. Let me know if you need help scheduling or have any other questions! |
## 3. Expected Behaviour
The expected behaviour is as follows. `user/01` sets his preferred day to Monday and Agent should recall Monday when asked by the user what their preferred day is.

Similar for user_01. `user_01` sets his preferred day to Friday and agent should recall Friday when asked by the user what their preferred day is.

Switching between user IDs should not affect their respective conversation histories.
## 4. Actual Behaviour
The actual behaviour is as follows. `user/01` sets his preferred day to Monday.

User ID is swapped to `user_01` and the same is done except Friday is the user's preferred day.

Now it is established that `user/01` prefers Monday and `user_01` prefers Friday.

When switching user ID back to `user/01` and querying the agent what this user's preferred day was, the agent did not return Monday but instead Friday.

The JUnit test expected First conversation, but instead received Second conversation. The trace showed message counts increasing from 2 to 4 to 6 despite switching users. Sequence 25 also shows that the agent incorrectly recalled Friday.

![Original failed JUnit test](B7-Nabil-Evidence/01-junit-failure.png)

*Figure 1: Original JUnit test failure before implementing the fix.*

![First user sets Monday](B7-Nabil-Evidence/07-before-fix-set-monday.png)

*Figure 2: User/01 setting Monday as the preferred grooming day.*

![Second user sets Friday](B7-Nabil-Evidence/08-before-fix-set-friday.png)

*Figure 3: User_01 setting Friday as the preferred grooming day.*

![Incorrect application response](B7-Nabil-Evidence/02-incorrect-recall.png)

*Figure 4: Incorrect recall of Friday when querying user/01.*
## 5. Diagnosis
The problem came from the original code that was responsible for these naming collisions. Below was the original code:

```java
String safe = String.valueOf(memoryId).replaceAll("[^A-Za-z0-9_-]", "_");
```

This code's purpose was to convert user IDs into safe filenames so that each user's conversation history could be stored in a JSON file. This, however, introduced a new problem.

Both `user/01` and `user_01` were leading to the same filename, which was `user_01.json`. This led to both users accessing the same file, which led to their conversation histories getting mixed up.

This code is necessary for certain characters like `/` or `\`. These characters can interfere with file paths so they had to be converted.

Now, how exactly did this go wrong? The developer's approach was not wrong, the filename were safer, just that it did not ensure that different user IDs always produced different filenames.

**Table 1: Original filename generation behaviour**

| Original User ID | Generated Filename | Result |
|------------------|--------------------|--------|
| `OWN-01` | `OWN-01.json` | No collision |
| `user/01` | `user_01.json` | **Collision** |
| `user_01` | `user_01.json` | **Collision** |
| `user?01` | `user_01.json` | **Collision** |
| `user:01` | `user_01.json` | **Collision** |

Notice that four different user IDs produced the same filenames. This is known as a filename collision. The original code just overlooked filename uniqueness, leading different users to read and write from the same JSON file.

## 6. Implemented Fix
My initial solution to this problem was to encode every user ID using hexadecimal. The reason being that I believed that by doing so, it will preserve the original characters instead of just replacing them with different characters with the same underscore.

**Table 2: Hexadecimal representation of user IDs**

| Original User ID | Hexadecimal Representation |
|------------------|----------------------------|
| `user/01` | `757365722f3031` |
| `user_01` | `757365725f3031` |

Notice how the `/` becomes `2f`, whereas the `_` becomes `5f`. This means that there is a distinction between the two user IDs and that it was preserved.

Just when I believed I solved this issue, I realized another issue, a backward compatibility issue. By doing this, I have changed the file names unnecessarily.

**Table 3: Impact of the initial hexadecimal encoding solution**

| Original User ID | Original Filename | Initial Solution |
|------------------|-------------------|------------------|
| `OWN-01` | `OWN-01.json` | `4f574e2d3031.json` |
| `user_01` | `user_01.json` | `757365725f3031.json` |

This change lead to four unit tests failing because they were expecting the original filenames. This also meant that existing conversations stored with standard filenames would no longer be retrieved from those filenames.

This all lead to my final solution, which had three stages; first was to preserve standard user IDs:
```java
String id = String.valueOf(memoryId);
if (id.matches("[A-Za-z0-9_-]+")) {
return dir.resolve(id + ".json");
}
```

Second was to Encode IDs containing unsupported characters:
```java
String safe = java.util.HexFormat.of().formatHex(
id.getBytes(java.nio.charset.StandardCharsets.UTF_8)
);
```

Last was to introduce a reserved prefix:
```java
return dir.resolve("~" + safe + ".json");
```
the ~ prefix distinguishes encoded filenames from standard filenames. This would allow standard user IDs that just so happened to resemble a hexadecimal string to not collide with an encoded filename.

With all this, here is what it would look like

**Table 4: Filename generation after the implemented fix**

| Original User ID | Original Filename | Final Filename |
|------------------|-------------------|----------------|
| `OWN-01` | `OWN-01.json` | `OWN-01.json` |
| `user/01` | `user_01.json` | `~757365722f3031.json` |
| `user_01` | `user_01.json` | `user_01.json` |

![Implemented filename generation fix](B7-Nabil-Evidence/09-filefor-implemented-fix.png)

*Figure 5: Revised fileFor() implementation in FileChatMemoryStore.java.*
## 7. Regression Test and Verification

### 7.1 Regression Test
I reran the original `preventsMemoryCollisionsBetweenDifferentUserIds()` test after modifying the `fileFor()` method.

The test failed before the fix because both user IDs were accessing the same JSON file. The fix led to the test passing because each user could now retrieve their own stored messages.

By retaining this test, I was able to detect this issue should it appear again in the future.

**Table 5: Regression test results**

| Test Details | Result |
|--------------|--------|
| Test class | `FileChatMemoryStoreTest.java` |
| Test method | `preventsMemoryCollisionsBetweenDifferentUserIds()` |
| Before fix | **FAILED** |
| After fix | **PASSED** |

### 7.2 Application Verification
Even with the test passing, it was not enough. I wanted to verify that the solution actually worked within the actual application, so I did some tests and was able to showcase the fix.
**Table 6: Application behaviour before and after the fix**

| User ID | Expected Preference | Before Fix | After Fix |
|---------|---------------------|------------|-----------|
| `user/01` | Monday | Friday (Incorrect) | Monday (Correct) |
| `user_01` | Friday | Not independently verified | Friday (Correct) |

**Source:** `runtime/traces/trace-2026-12-09.jsonl`

**Relevant sequences:** 39, 40, 43 and 44

| Sequence | Event | Message Count | Extracted Message |
|----------|-------|---------------|-------------------|
| 39 | model.request | 4 | What is my preferred grooming day? |
| 40 | model.response | N/A | Your preferred grooming day is Monday. |
| 43 | model.request | 4 | What is my preferred grooming day? |
| 44 | model.response | N/A | Your preferred grooming day is Friday. |

![First user sets Monday after fix](B7-Nabil-Evidence/10-after-fix-set-monday.png)

*Figure 6: User/01 setting Monday as the preferred grooming day after the fix.*

![Second user sets Friday after fix](B7-Nabil-Evidence/11-after-fix-set-friday.png)

*Figure 7: User_01 setting Friday as the preferred grooming day after the fix.*

![Correct recall for first user](B7-Nabil-Evidence/03-correct-recall-user-one.png)

*Figure 8: Successful recall of Monday for user/01.*

![Correct recall for second user](B7-Nabil-Evidence/04-correct-recall-user-two.png)

*Figure 9: Successful recall of Friday for user_01.*

![Separate memory files](B7-Nabil-Evidence/05-separate-memory-files.png)

*Figure 10: Separate JSON memory files following the implemented fix.*

As you can see, two JSON files were generated after the fix.
### 7.3 Final Maven Verification
After verifying these two steps, I ran
```bash
mvn verify
```
In order to fully ensure that there were no introduced failures into the project from my modifications


**Table 7: Final Maven verification results**

| Verification | Result |
|--------------|--------|
| Tests run | 72 |
| Tests passed | 72 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Success rate | 100% |
| Build status | **BUILD SUCCESS** |
![Final Maven verification](B7-Nabil-Evidence/06-maven-build-success.png)

*Figure 11: Final Maven verification with all 72 tests passing.*

[View full Maven verification output](B7-Nabil-Evidence/06-maven-build-success.txt)

With that, all tests were ran and all of them passed, ensuring me that no issues were introduced during my modifications.

![Trace integrity verification](B7-Nabil-Evidence/12-trace-integrity-verification.png)

*Figure 12: Successful hash-chain verification of both trace files.*
## 8. Remaining Limitations
Despite my fix, there are still some limitations to talk about.

1. Case sensitivity
I have yet to implement a fix to issues relating to Windows, where the OS uses case-insensitive filesystem.

**Table 8: Potential filename collision on case-insensitive filesystems**

| Original User ID | Generated Filename | Potential Result |
|------------------|--------------------|------------------|
| `User01` | `User01.json` | **Collision** |
| `user01` | `user01.json` | **Collision** |

Even though these filenames look different, Windows may treat them as the same file.

2. Filename Length
Hexadecimal encoding represents each byte using two hexadecimal characters. Because of this, encoding long user IDs would increase the filename length.

**Table 9: Impact of hexadecimal encoding on filename length**

| Original User ID Length (ASCII) | Encoded Length | Total Filename Length |
|---------------------------------|----------------|-----------------------|
| 10 characters | 20 characters | 26 characters |
| 50 characters | 100 characters | 106 characters |
| 150 characters | 300 characters | 306 characters |

Long user IDs will exceed the filesystem's filename length limit
