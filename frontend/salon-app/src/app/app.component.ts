import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, NavigationEnd, Router } from '@angular/router';
import { filter, map } from 'rxjs';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  standalone: false
})
export class AppComponent implements OnInit {
  hideNavbar = false;

  constructor(
    private router: Router,
    private route: ActivatedRoute,
    private auth: AuthService
  ) {
    this.router.events.pipe(
      filter(e => e instanceof NavigationEnd),
      map(() => {
        let r = this.route;
        while (r.firstChild) r = r.firstChild;
        return r.snapshot.data['hideNavbar'] === true;
      })
    ).subscribe(hide => this.hideNavbar = hide);
  }

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      this.auth.loadMe().subscribe({ error: () => {} });
    }
  }
}
