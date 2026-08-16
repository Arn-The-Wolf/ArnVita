import { useCallback, useMemo, useState } from "react";
import { ScrollView, Text } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { EmptyState, ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { VisitCard } from "../../src/components/VisitCard";
import { isoDate } from "../../src/format";
import type { AppointmentView } from "../../src/types";

export default function DoctorSchedule() {
  const [items, setItems] = useState<AppointmentView[] | null>(null);
  const [error, setError] = useState("");

  useFocusEffect(
    useCallback(() => {
      setError("");
      apiClient
        .get<AppointmentView[]>("/api/appointments")
        .then(setItems)
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load the schedule."));
    }, []),
  );

  const today = isoDate(new Date());
  const todays = useMemo(
    () =>
      (items ?? []).filter((item) => {
        const local = new Date(item.startAt).toLocaleDateString("en-CA", { timeZone: "America/New_York" });
        return local === today;
      }),
    [items, today],
  );

  return (
    <Screen>
      <Eyebrow>Doctor</Eyebrow>
      <Title>Today’s board</Title>
      <Text style={{ color: "#5B6F6A" }}>Tap a visit to add notes or a prescription. Prior versions stay in the chart.</Text>
      <ScrollView contentContainerStyle={{ gap: 12, paddingBottom: 32 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!items ? <Spinner label="Loading today’s visits" /> : null}
        {items && todays.length === 0 ? <EmptyState title="No visits today" body="When patients book into your hours, they will appear here." /> : null}
        {todays.map((visit) => (
          <VisitCard key={visit.id} visit={visit} showPatient onPress={() => router.push(`/(doctor)/visit/${visit.id}`)} />
        ))}
      </ScrollView>
    </Screen>
  );
}
