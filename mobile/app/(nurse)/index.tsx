import { useCallback, useMemo, useState } from "react";
import { ScrollView, Text } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { EmptyState, ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { VisitCard } from "../../src/components/VisitCard";
import { isoDate } from "../../src/format";
import type { AppointmentView } from "../../src/types";

export default function NurseBoard() {
  const [items, setItems] = useState<AppointmentView[] | null>(null);
  const [error, setError] = useState("");

  useFocusEffect(
    useCallback(() => {
      apiClient
        .get<AppointmentView[]>("/api/appointments")
        .then(setItems)
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load the board."));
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
      <Eyebrow>Nurse</Eyebrow>
      <Title>Clinic board</Title>
      <Text style={{ color: "#5B6F6A" }}>Room patients and add visit notes. Prescriptions stay with the doctor.</Text>
      <ScrollView contentContainerStyle={{ gap: 12, paddingBottom: 32 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!items ? <Spinner label="Loading the board" /> : null}
        {items && todays.length === 0 ? <EmptyState title="Quiet day" body="Today’s appointments will land here as they are booked." /> : null}
        {todays.map((visit) => (
          <VisitCard key={visit.id} visit={visit} showPatient onPress={() => router.push(`/(nurse)/visit/${visit.id}`)} />
        ))}
      </ScrollView>
    </Screen>
  );
}
