import { Component } from '@angular/core';


@Component({
  selector: 'app-settings',
  templateUrl: './settings.html',
  styleUrls: ['./settings.css'],
  standalone: false
})

export class Settings {
  unlocked = false;
  password = '';
  error = '';
  activeTab: 'SMENE' | 'RADNO_VREME' = 'SMENE';


  // unlock() {
  //   if (this.password === '0108') {
  //     this.unlocked = true;
  //     this.error = '';
  //   } else {
  //     this.error = 'Pogrešna šifra';
  //   }
  // }
}
