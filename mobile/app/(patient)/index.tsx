import { useCallback, useState } from "react";
import { RefreshControl, ScrollView } from "react-native";
import { router, useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { useAuth } from "../../src/auth";
import { EmptyState, ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { VisitCard } from "../../src/components/VisitCard";
import type { AppointmentView } from "../../src/types";

export default function PatientHome() {
  const { user } = useAuth();
  const [items, setItems] = useState<AppointmentView[] | null>(null);
  const [error, setError] = useState("");
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(() => {
    setError("");
    return apiClient
      .get<AppointmentView[]>("/api/appointments")
      .then(setItems)
      .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load visits."));
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  const upcoming = (items ?? []).filter((item) => item.status === "SCHEDULED" && new Date(item.startAt) > new Date());

  return (
    <Screen>
      <Eyebrow>Patient</Eyebrow>
      <Title>Hello, {user?.firstName}.</Title>
      <ScrollView
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={async () => {
              setRefreshing(true);
              await load();
              setRefreshing(false);
            }}
          />
        }
        contentContainerStyle={{ gap: 12, paddingBottom: 32 }}
      >
        {error ? <ErrorBanner message={error} onRetry={() => void load()} /> : null}
        {!items && !error ? <Spinner label="Loading your visits" /> : null}
        {items && upcoming.length === 0 ? (
          <EmptyState title="No upcoming visits" body="Book a time that is actually free — double-booking is blocked on the server." />
        ) : null}
        {upcoming.map((visit) => (
          <VisitCard key={visit.id} visit={visit} onPress={() => router.push("/(patient)/book")} />
        ))}
      </ScrollView>
    </Screen>
  );
}
