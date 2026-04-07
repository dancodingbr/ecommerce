import { inject, Injectable } from '@angular/core';
import { Apollo, gql } from 'apollo-angular';
import { map, Observable } from 'rxjs';

const ME_QUERY = gql`
  query Me {
    me {
      memberSince
    }
  }
`;

@Injectable({
  providedIn: 'root',
})
export class UserProfileService {
  private apollo = inject(Apollo);

  getProfile(): Observable<{ memberSince: string } | undefined> {
    return this.apollo
      .query<{ me: { memberSince: string } }>({
        query: ME_QUERY,
        fetchPolicy: 'network-only',
      })
      .pipe(map((result) => result.data?.me));
  }
}
