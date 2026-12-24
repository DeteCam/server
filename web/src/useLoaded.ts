import { useEffect, useState } from 'react'

type Loaded<T> = { data?: T; error?: string }

/** 서버에서 받아 온다. key가 바뀌면 다시 받고, 그사이 늦게 온 앞의 답은 버린다. */
export function useLoaded<T>(load: () => Promise<T>, key: string | null | undefined): Loaded<T> {
  const [loaded, setLoaded] = useState<Loaded<T> & { key?: string | null }>({})
  useEffect(() => {
    let wanted = true
    load().then(
      (data) => wanted && setLoaded({ key, data }),
      (error: Error) => wanted && setLoaded({ key, error: error.message }),
    )
    return () => {
      wanted = false
    }
    // load는 그릴 때마다 새로 만들어지므로 key만 본다
  }, [key])
  return loaded.key === key ? loaded : {}
}
