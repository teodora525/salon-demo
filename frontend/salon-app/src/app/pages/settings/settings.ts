import { Component } from '@angular/core';

@Component({
  selector: 'app-settings',
  templateUrl: './settings.html',
  styleUrls: ['./settings.css'],
  standalone: false
})
export class Settings {
  activeTab: 'MESECNI_PREGLED' | 'RADNO_VREME' = 'MESECNI_PREGLED';
}
