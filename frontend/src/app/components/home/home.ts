import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { RouterModule } from '@angular/router';
import { ProductList } from '../product-list/product-list';

@Component({
  selector: 'app-home',
  imports: [CommonModule, RouterModule, ProductList],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {

  currentYear: number = new Date().getFullYear();

}
