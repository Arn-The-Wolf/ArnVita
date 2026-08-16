import { useCallback, useState } from "react";
import { ScrollView, StyleSheet, Text, View } from "react-native";
import { useFocusEffect } from "expo-router";
import { apiClient, HttpError } from "../../src/api";
import { Card, ErrorBanner, Eyebrow, Screen, Spinner, Title } from "../../src/components/Ui";
import { colors } from "../../src/theme";
import type { AnalyticsView } from "../../src/types";

export default function AdminHome() {
  const [data, setData] = useState<AnalyticsView | null>(null);
  const [error, setError] = useState("");

  useFocusEffect(
    useCallback(() => {
      apiClient
        .get<AnalyticsView>("/api/admin/analytics")
        .then(setData)
        .catch((err: unknown) => setError(err instanceof HttpError ? err.message : "Could not load analytics."));
    }, []),
  );

  return (
    <Screen>
      <Eyebrow>Admin</Eyebrow>
      <Title>Clinic pulse</Title>
      <ScrollView contentContainerStyle={{ gap: 12, paddingBottom: 32 }}>
        {error ? <ErrorBanner message={error} /> : null}
        {!data ? <Spinner label="Loading this week" /> : null}
        {data ? (
          <View style={styles.grid}>
            <Stat label="This week" value={String(data.appointmentsThisWeek)} />
            <Stat label="Today" value={String(data.scheduledToday)} />
            <Stat label="Completed" value={String(data.completedThisWeek)} />
            <Stat label="No-show rate" value={`${data.noShowRate}%`} />
            <Stat label="Cancelled" value={String(data.cancelledThisWeek)} />
            <Stat label="No-shows" value={String(data.noShowsThisWeek)} />
          </View>
        ) : null}
        <Card>
          <Text style={{ fontWeight: "700", color: colors.ink }}>How to read this</Text>
          <Text style={{ color: colors.muted }}>
            No-show rate is missed visits divided by completed + missed visits this week. Cancelled slots are tracked separately.
          </Text>
        </Card>
      </ScrollView>
    </Screen>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <Card style={styles.stat}>
      <Text style={styles.statValue}>{value}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </Card>
  );
}

const styles = StyleSheet.create({
  grid: { flexDirection: "row", flexWrap: "wrap", gap: 10 },
  stat: { width: "48%" },
  statValue: { fontSize: 28, fontWeight: "700", color: colors.tealDeep },
  statLabel: { color: colors.muted, marginTop: 4 },
});
