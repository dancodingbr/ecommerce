import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-order-success',
  imports: [RouterLink],
  templateUrl: './order-success.html',
  styleUrl: './order-success.scss',
})
export class OrderSuccess implements OnInit {

  orderInfo: any;

  ngOnInit(): void {
    this.orderInfo = window.history.state?.['orderResponse'];
  }

}
