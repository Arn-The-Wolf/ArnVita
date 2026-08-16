import { useCallback, useState } from "react";
import { ScrollView, Text } from "react-native";
import { useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { useAuth } from "../../src/auth";
import { Button, Card, ErrorBanner, Eyebrow, Field, Screen, Spinner, Title } from "../../src/components/Ui";
import { formatDateTime, weekdayName } from "../../src/format";
import { colors } from "../../src/theme";
import type { AvailabilityWindow, TimeOffView } from "../../src/types";

export default function AvailabilityScreen() {
  const { user } = useAuth();
  const doctorId = user?.profileId;
  const [windows, setWindows] = useState<AvailabilityWindow[]>([]);
  const [timeOff, setTimeOff] = useState<TimeOffView[]>([]);
  const [startAt, setStartAt] = useState("");
  const [endAt, setEndAt] = useState("");
  const [reason, setReason] = useState("Personal time");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!doctorId) return;
    Promise.all([
      apiClient.get<AvailabilityWindow[]>(`/api/doctors/${doctorId}/availability`),
      apiClient.get<TimeOffView[]>(`/api/doctors/${doctorId}/time-off`),
    ])
      .then(([w, t]) => {
        setWindows(w);
        setTimeOff(t);
      })
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load availability."));
  }, [doctorId]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  async function addTimeOff() {
    if (!doctorId) return;
    setBusy(true);
    try {
      await apiClient.post(`/api/doctors/${doctorId}/time-off`, {
        startAt: new Date(startAt).toISOString(),
        endAt: new Date(endAt).toISOString(),
        reason,
      });
      setStartAt("");
      setEndAt("");
      load();
    } catch (err) {
      setError(err instanceof HttpError ? err.message : "Could not block time.");
    } finally {
      setBusy(false);
    }
  }

  if (!doctorId) {
    return (
      <Screen>
        <Spinner label="Loading your profile" />
      </Screen>
    );
  }

  return (
    <Screen>
      <Eyebrow>Schedule</Eyebrow>
      <Title>Working hours</Title>
      <ScrollView contentContainerStyle={{ gap: 12, paddingBottom: 40 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {windows.map((window) => (
          <Card key={`${window.dayOfWeek}-${window.startTime}`}>
            <Text style={{ fontWeight: "700", color: colors.ink }}>{weekdayName(window.dayOfWeek)}</Text>
            <Text style={{ color: colors.muted }}>{window.startTime.slice(0, 5)} – {window.endTime.slice(0, 5)}</Text>
          </Card>
        ))}
        <Text style={{ fontWeight: "700" }}>Block time off</Text>
        <Field label="Start (YYYY-MM-DDTHH:mm)" value={startAt} onChangeText={setStartAt} placeholder="2026-08-20T12:00" />
        <Field label="End (YYYY-MM-DDTHH:mm)" value={endAt} onChangeText={setEndAt} placeholder="2026-08-20T17:00" />
        <Field label="Reason" value={reason} onChangeText={setReason} />
        <Button label={busy ? "Saving…" : "Add time off"} onPress={() => void addTimeOff()} disabled={busy} />
        {timeOff.map((block) => (
          <Card key={block.id}>
            <Text style={{ fontWeight: "700" }}>{block.reason ?? "Time off"}</Text>
            <Text style={{ color: colors.muted }}>{formatDateTime(block.startAt)} → {formatDateTime(block.endAt)}</Text>
          </Card>
        ))}
      </ScrollView>
    </Screen>
  );
}
