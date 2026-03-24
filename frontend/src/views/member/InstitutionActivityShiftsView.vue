<template>
  <v-card class="m-5">
    <v-card-title>
      <span>Manage Shifts</span>
      <v-spacer></v-spacer>
      <v-btn color="primary" dark @click="goBack" data-cy="backButton">
        Back to Activities
      </v-btn>
    </v-card-title>

    <v-card-text>
      <v-data-table
        :headers="headers"
        :items="shifts"
        :items-per-page="5"
        class="elevation-1"
        data-cy="shiftsTable"
      >
        <template v-slot:[`item.participantsLimit`]="{ item }">
          {{ item.currentParticipants || 0 }} / {{ item.participantsLimit }}
        </template>
      </v-data-table>
    </v-card-text>
  </v-card>
</template>

<script lang="ts">
import { Component, Vue, Prop } from 'vue-property-decorator';
import RemoteServices from '@/services/RemoteServices';
import Shift from '@/models/shift/Shift';

@Component
export default class InstitutionActivityShiftsView extends Vue {
  //Receives the activity ID from the route
  @Prop({ type: String, required: true }) readonly activityId!: string;

  shifts: Shift[] = [];
  
  headers = [
    { text: 'Start Time', value: 'formattedStartTime', align: 'left', sortable: true },
    { text: 'End Time', value: 'formattedEndTime', align: 'left', sortable: true },
    { text: 'Capacity', value: 'participantsLimit', align: 'center', sortable: true },
    { text: 'Location', value: 'location', align: 'left', sortable: true }
  ];

  // When the page is loaded, fetch the shifts
  async created() {
    await this.$store.dispatch('loading');
    await this.getShifts();
    await this.$store.dispatch('clearLoading');
  }

  // Fetches the shifts from the backend via the API
  async getShifts() {
    try {
      this.shifts = await RemoteServices.getActivityShifts(Number(this.activityId));
    } catch (error: any) {
      await this.$store.dispatch('error', error);
    }
  }

  // Navigates back to the institution's activity list
  goBack() {
    this.$router.push({ name: 'institution-activities' });
  }
}
</script>