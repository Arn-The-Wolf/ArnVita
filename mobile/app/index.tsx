import { Redirect } from "expo-router";
import { View } from "react-native";
import { dashboardPath, useAuth } from "../src/auth";
import { Spinner } from "../src/components/Ui";
import { colors } from "../src/theme";

export default function Index() {
  const { user, loading } = useAuth();
  if (loading) {
    return (
      <View style={{ flex: 1, alignItems: "center", justifyContent: "center", backgroundColor: colors.foam }}>
        <Spinner label="Opening Vitaline" />
      </View>
    );
  }
  if (!user) {
    return <Redirect href="/login" />;
  }
  return <Redirect href={dashboardPath(user.role) as never} />;
}
