import { Pressable, StyleSheet, Text, View } from "react-native";
import type { AppointmentView } from "../types";
import { formatDateTime } from "../format";
import { colors } from "../theme";
import { Card, StatusBadge } from "./Ui";

export function VisitCard({
  visit,
  onPress,
  showPatient,
}: {
  visit: AppointmentView;
  onPress?: () => void;
  showPatient?: boolean;
}) {
  const content = (
    <Card>
      <View style={styles.row}>
        <View style={{ flex: 1 }}>
          <Text style={styles.kicker}>{visit.specialty}</Text>
          <Text style={styles.name}>{showPatient ? visit.patientName : visit.doctorName}</Text>
          <Text style={styles.meta}>{formatDateTime(visit.startAt)}</Text>
          <Text style={styles.reason}>{visit.reason}</Text>
        </View>
        <StatusBadge status={visit.status} />
      </View>
    </Card>
  );
  if (!onPress) return content;
  return (
    <Pressable onPress={onPress} style={({ pressed }) => pressed && { opacity: 0.85 }}>
      {content}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", gap: 12, alignItems: "flex-start" },
  kicker: { color: colors.muted, fontSize: 12, fontWeight: "600" },
  name: { fontSize: 20, fontWeight: "600", color: colors.ink, marginTop: 2 },
  meta: { color: colors.muted, marginTop: 4 },
  reason: { marginTop: 8, color: colors.ink },
});
