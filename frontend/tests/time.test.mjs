import { test } from "node:test";
import assert from "node:assert/strict";
import { shanghaiDate, bookingDates, slotTime, slotLabels, shanghaiSlotLabel } from "../src/equipment/time.ts";

test("Shanghai date crosses UTC day independently of host timezone", () => {
  assert.equal(shanghaiDate(new Date("2030-04-30T16:00:00Z")), "2030-05-01");
  assert.equal(shanghaiDate(new Date("2030-04-30T15:59:59Z")), "2030-04-30");
});
test("seven inclusive booking dates cross month and year", () => {
  assert.deepEqual(bookingDates(new Date("2030-12-30T16:00:00Z")),
    ["2030-12-31", "2031-01-01", "2031-01-02", "2031-01-03", "2031-01-04", "2031-01-05", "2031-01-06"]);
});
test("slot labels and UTC times display in Shanghai", () => {
  assert.equal(slotTime("2030-05-01T00:00:00Z"), "08:00");
  assert.equal(slotTime("2030-05-01T11:30:00Z"), "19:30");
  assert.equal(slotTime("2030-05-01T12:00:00Z"), "20:00");
  assert.deepEqual(Object.keys(slotLabels), ["FREE", "OCCUPIED", "MAINTENANCE", "PAST"]);
});
test("Shanghai slot range includes date and end time", () => {
  assert.equal(
    shanghaiSlotLabel("2026-11-22T06:30:00Z", "2026-11-22T07:00:00Z"),
    "2026-11-22 14:30–15:00",
  );
});
