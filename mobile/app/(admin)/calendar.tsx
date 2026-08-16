import { useCallback, useState } from "react";
import { ScrollView } from "react-native";
import { useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { VisitCard } from "../../src/components/VisitCard";
import { addDays, isoDate } from "../../src/format";
import type { AppointmentView } from "../../src/types";

export default function AdminCalendar() {
  const [items, setItems] = useState<AppointmentView[] | null>(null);
  const [error, setError] = useState("");
  const from = isoDate(addDays(new Date(), -1));
  const to = isoDate(addDays(new Date(), 13));

  useFocusEffect(
    useCallback(() => {
      apiClient
        .get<AppointmentView[]>(`/api/admin/appointments?from=${from}&to=${to}`)
        .then(setItems)
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load the calendar."));
    }, [from, to]),
  );

  return (
    <Screen>
      <Eyebrow>Clinic</Eyebrow>
      <Title>Two-week calendar</Title>
      <ScrollView contentContainerStyle={{ gap: 10, paddingBottom: 32 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!items ? <Spinner label="Loading appointments" /> : null}
        {items?.map((visit) => (
          <VisitCard key={visit.id} visit={visit} showPatient />
        ))}
      </ScrollView>
    </Screen>
  );
}
